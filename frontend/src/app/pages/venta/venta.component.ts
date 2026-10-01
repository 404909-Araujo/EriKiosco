import { Component, ElementRef, OnInit, computed, inject, signal, viewChild } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Caja, METODOS_PAGO, MetodoPago, Producto, Venta, nombreMetodo } from '../../core/models';
import { ProductosService } from '../../core/services/productos.service';
import { VentasService } from '../../core/services/ventas.service';
import { CajaService } from '../../core/services/caja.service';
import { mensajeDeError } from '../../core/errores';

interface Renglon {
  producto: Producto;
  cantidad: number;
}

@Component({
  selector: 'app-venta',
  imports: [FormsModule, CurrencyPipe, DecimalPipe, RouterLink],
  templateUrl: './venta.component.html',
})
export class VentaComponent implements OnInit {
  private productosService = inject(ProductosService);
  private ventasService = inject(VentasService);
  private cajaService = inject(CajaService);

  private buscador = viewChild<ElementRef<HTMLInputElement>>('buscador');

  readonly metodos = METODOS_PAGO;
  readonly nombreMetodo = nombreMetodo;

  caja = signal<Caja | null | undefined>(undefined); // undefined = cargando
  productos = signal<Producto[]>([]);
  busqueda = signal('');
  carrito = signal<Renglon[]>([]);
  metodo = signal<MetodoPago>('EFECTIVO');
  pagaCon = signal<number | null>(null);
  cobrando = signal(false);
  error = signal('');
  ultimaVenta = signal<{ venta: Venta; vuelto: number | null } | null>(null);

  /** Productos que coinciden con lo escrito (por nombre, categoría o código). */
  filtrados = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    if (!texto) return this.productos().slice(0, 30);
    return this.productos()
      .filter(p => p.nombre.toLowerCase().includes(texto)
        || p.categoria.toLowerCase().includes(texto)
        || (p.codigoBarras ?? '').includes(texto))
      .slice(0, 30);
  });

  total = computed(() => this.carrito().reduce((s, r) => s + r.producto.precio * r.cantidad, 0));
  cantidadItems = computed(() => this.carrito().reduce((s, r) => s + r.cantidad, 0));
  vuelto = computed(() => {
    const paga = this.pagaCon();
    return this.metodo() === 'EFECTIVO' && paga != null ? paga - this.total() : null;
  });
  puedeCobrar = computed(() =>
    !!this.caja() && this.carrito().length > 0 && !this.cobrando()
    && this.carrito().every(r => r.cantidad > 0)
    && (this.vuelto() === null || this.vuelto()! >= 0));

  ngOnInit(): void {
    this.cargarProductos();
    this.cajaService.actual().subscribe({
      next: c => this.caja.set(c),
      error: err => { this.caja.set(null); this.error.set(mensajeDeError(err)); },
    });
  }

  /** Enter en el buscador: si es un código de barras exacto, agrega el producto directo. */
  alPresionarEnter(): void {
    const texto = this.busqueda().trim();
    if (!texto) return;
    const porCodigo = this.productos().find(p => p.codigoBarras === texto);
    if (porCodigo) {
      this.agregar(porCodigo);
      return;
    }
    const resultados = this.filtrados();
    if (resultados.length === 1) {
      this.agregar(resultados[0]);
      return;
    }
    if (/^\d{4,}$/.test(texto)) {
      // puede ser un código que no está en la lista cargada: preguntarle al backend
      this.productosService.porCodigo(texto).subscribe({
        next: p => this.agregar(p),
        error: err => { this.error.set(mensajeDeError(err)); this.limpiarBuscador(); },
      });
    }
  }

  agregar(producto: Producto): void {
    this.error.set('');
    this.ultimaVenta.set(null);
    const enCarrito = this.carrito().find(r => r.producto.id === producto.id);
    const cantidad = (enCarrito?.cantidad ?? 0) + 1;
    if (cantidad > producto.stockActual) {
      this.error.set(`No hay más stock de ${producto.nombre} (disponible: ${producto.stockActual})`);
      return;
    }
    if (enCarrito) {
      this.cambiarCantidad(enCarrito, cantidad);
    } else {
      this.carrito.update(c => [...c, { producto, cantidad: 1 }]);
    }
    this.limpiarBuscador();
  }

  /**
   * Un lector de código de barras tipea y presiona Enter tan rápido que Angular puede no llegar a
   * enterarse del texto: si solo se pusiera la señal en '', no detectaría el cambio y el input
   * quedaría con el código viejo. Por eso también se limpia el elemento directamente.
   */
  private limpiarBuscador(): void {
    this.busqueda.set('');
    const input = this.buscador()?.nativeElement;
    if (input) input.value = '';
    this.enfocarBuscador();
  }

  cambiarCantidad(renglon: Renglon, cantidad: number): void {
    if (cantidad > renglon.producto.stockActual) {
      this.error.set(`No hay más stock de ${renglon.producto.nombre} (disponible: ${renglon.producto.stockActual})`);
      cantidad = renglon.producto.stockActual;
    }
    if (cantidad <= 0) {
      this.quitar(renglon);
      return;
    }
    this.carrito.update(c => c.map(r => r === renglon ? { ...r, cantidad } : r));
  }

  quitar(renglon: Renglon): void {
    this.carrito.update(c => c.filter(r => r !== renglon));
  }

  vaciar(): void {
    this.carrito.set([]);
    this.pagaCon.set(null);
    this.error.set('');
    this.enfocarBuscador();
  }

  cobrar(): void {
    if (!this.puedeCobrar()) return;
    this.cobrando.set(true);
    this.error.set('');
    const vuelto = this.vuelto();
    this.ventasService.registrar({
      metodoPago: this.metodo(),
      items: this.carrito().map(r => ({ productoId: r.producto.id, cantidad: r.cantidad })),
    }).subscribe({
      next: venta => {
        this.ultimaVenta.set({ venta, vuelto });
        this.carrito.set([]);
        this.pagaCon.set(null);
        this.metodo.set('EFECTIVO');
        this.cobrando.set(false);
        this.cargarProductos(); // el stock cambió
        this.enfocarBuscador();
      },
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cobrando.set(false);
      },
    });
  }

  private cargarProductos(): void {
    this.productosService.listar('', true).subscribe({
      next: p => this.productos.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  private enfocarBuscador(): void {
    setTimeout(() => this.buscador()?.nativeElement.focus());
  }
}
