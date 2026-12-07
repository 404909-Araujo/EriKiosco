import { Component, ElementRef, HostListener, Injector, OnInit, afterNextRender, computed, effect, inject, signal, viewChild } from '@angular/core';
import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Caja, METODOS_PAGO, MetodoPago, Producto, Promocion, Venta, nombreMetodo, stockEnCajas } from '../../core/models';
import { ProductosService } from '../../core/services/productos.service';
import { PromocionesService } from '../../core/services/promociones.service';
import { NuevaVenta, VentasService } from '../../core/services/ventas.service';
import { CajaService } from '../../core/services/caja.service';
import { TicketService } from '../../core/ticket.service';
import { AuthService } from '../../core/auth.service';
import { mensajeDeError } from '../../core/errores';
import { borrarBorrador, guardarBorrador, leerBorrador } from '../../core/borrador';

/** Un renglón del carrito: un producto suelto o una promoción (combo). */
type Renglon =
  | { tipo: 'producto'; producto: Producto; cantidad: number; porCaja: boolean }
  | { tipo: 'promo'; promo: Promocion; cantidad: number };

/** Lo mínimo que se guarda para reconstruir el carrito: tipo, id, cantidad y presentación. */
interface BorradorVenta {
  items: { tipo: 'producto' | 'promo'; id: number; cantidad: number; porCaja?: boolean }[];
}

@Component({
  selector: 'app-venta',
  imports: [FormsModule, CurrencyPipe, DecimalPipe, RouterLink],
  templateUrl: './venta.component.html',
})
export class VentaComponent implements OnInit {
  private productosService = inject(ProductosService);
  private promocionesService = inject(PromocionesService);
  private ventasService = inject(VentasService);
  private cajaService = inject(CajaService);
  tickets = inject(TicketService);
  auth = inject(AuthService);
  private injector = inject(Injector);

  private buscador = viewChild<ElementRef<HTMLInputElement>>('buscador');
  private seccionVenta = viewChild<ElementRef<HTMLElement>>('venta');

  readonly metodos = METODOS_PAGO;
  readonly nombreMetodo = nombreMetodo;
  readonly stockEnCajas = stockEnCajas;

  caja = signal<Caja | null | undefined>(undefined); // undefined = cargando
  productos = signal<Producto[]>([]);
  promociones = signal<Promocion[]>([]);
  busqueda = signal('');
  /** Categoría elegida en los filtros (null = todas). */
  categoria = signal<string | null>(null);
  carrito = signal<Renglon[]>([]);
  metodo = signal<MetodoPago>('EFECTIVO');
  pagaCon = signal<number | null>(null);
  cobrando = signal(false);
  error = signal('');
  aviso = signal('');
  ultimaVenta = signal<{ venta: Venta; pagaCon: number | null; vuelto: number | null } | null>(null);

  /** Borrador leído al abrir: se aplica cuando termina de llegar el catálogo. */
  private borradorPendiente = leerBorrador<BorradorVenta>(this.claveBorrador);
  private puedeGuardar = false;

  /** Cada usuario ve su propio carrito guardado en este equipo. */
  private get claveBorrador(): string {
    return `venta-${this.auth.usuario()?.id ?? 'anon'}`;
  }

  /** Productos que coinciden con lo escrito (por nombre, categoría o código). */
  filtrados = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    if (!texto) {
      const cat = this.categoria();
      return this.productos().filter(p => cat === null || p.categoria === cat).slice(0, 60);
    }
    // al buscar o escanear se mira todo el catálogo, sin importar la categoría elegida
    return this.productos()
      .filter(p => p.nombre.toLowerCase().includes(texto)
        || p.categoria.toLowerCase().includes(texto)
        || (p.codigoBarras ?? '').includes(texto)
        || (p.codigoBarrasCaja ?? '').includes(texto))
      .slice(0, 60);
  });

  categorias = computed(() =>
    [...new Set(this.productos().map(p => p.categoria))].sort((a, b) => a.localeCompare(b, 'es')));

  /** Cuántas unidades de cada producto suelto hay en la venta (para marcarlo en la grilla). */
  cantidadesEnCarrito = computed(() => {
    const m = new Map<number, number>();
    for (const r of this.carrito()) {
      if (r.tipo !== 'producto') continue;
      const unidades = r.porCaja ? (r.producto.unidadesPorCaja ?? 1) : 1;
      m.set(r.producto.id, (m.get(r.producto.id) ?? 0) + r.cantidad * unidades);
    }
    return m;
  });

  /** Billetes con los que probablemente paguen: los primeros que alcanzan para el total. */
  billetes = computed(() => [500, 1000, 2000, 5000, 10000, 20000].filter(b => b > this.total()).slice(0, 3));

  /** Promociones vigentes que coinciden con lo escrito (por su nombre o el de sus productos). */
  promosFiltradas = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    if (!texto) return this.promociones();
    return this.promociones().filter(p => p.nombre.toLowerCase().includes(texto)
      || p.items.some(i => i.productoNombre.toLowerCase().includes(texto)));
  });

  total = computed(() => this.carrito().reduce((s, r) => s + this.precio(r) * r.cantidad, 0));
  /** Total de unidades de stock que ocupa la venta (una caja suma sus unidades). */
  cantidadItems = computed(() => this.carrito().reduce((s, r) => s + r.cantidad * this.unidadesDe(r), 0));
  ahorroPromos = computed(() => this.carrito().reduce((s, r) => s + (r.tipo === 'promo' ? r.promo.ahorro * r.cantidad : 0), 0));

  /**
   * Productos para los que no alcanza el stock sumando todo el carrito:
   * los sueltos más los que van dentro de cada promoción.
   */
  faltantes = computed(() => {
    const necesario = new Map<number, { nombre: string; cantidad: number; stock: number }>();
    const sumar = (id: number, nombre: string, cantidad: number, stock: number) => {
      const actual = necesario.get(id);
      // el stock más nuevo es el de la lista de productos (se recarga después de cada venta)
      const stockActual = this.productos().find(p => p.id === id)?.stockActual ?? stock;
      necesario.set(id, { nombre, stock: stockActual, cantidad: (actual?.cantidad ?? 0) + cantidad });
    };
    for (const r of this.carrito()) {
      if (r.tipo === 'producto') {
        sumar(r.producto.id, r.producto.nombre, r.cantidad * this.unidadesDe(r), r.producto.stockActual);
      } else {
        for (const i of r.promo.items) {
          sumar(i.productoId, i.productoNombre, i.cantidad * r.cantidad, i.stockActual);
        }
      }
    }
    return [...necesario.values()]
      .filter(n => n.cantidad > n.stock)
      .map(n => `${n.nombre}: necesitás ${n.cantidad} y hay ${n.stock}`);
  });

  vuelto = computed(() => {
    const paga = this.pagaCon();
    return this.metodo() === 'EFECTIVO' && paga != null ? paga - this.total() : null;
  });
  puedeCobrar = computed(() =>
    !!this.caja() && this.carrito().length > 0 && !this.cobrando()
    && this.carrito().every(r => r.cantidad > 0)
    && this.faltantes().length === 0
    && (this.vuelto() === null || this.vuelto()! >= 0));

  constructor() {
    // Guarda el carrito para no perderlo si se cambia de pantalla sin cobrar.
    effect(() => {
      if (!this.puedeGuardar) return;
      const items = this.carrito().map(r => ({
        tipo: r.tipo,
        id: r.tipo === 'producto' ? r.producto.id : r.promo.id,
        cantidad: r.cantidad,
        porCaja: r.tipo === 'producto' ? r.porCaja : false,
      }));
      if (!items.length) {
        borrarBorrador(this.claveBorrador);
        return;
      }
      guardarBorrador(this.claveBorrador, { items } satisfies BorradorVenta);
    });
  }

  ngOnInit(): void {
    this.cargarCatalogo();
    this.cajaService.actual().subscribe({
      next: c => this.caja.set(c),
      error: err => { this.caja.set(null); this.error.set(mensajeDeError(err)); },
    });
  }

  // ---------- datos de cada renglón ----------

  nombre(r: Renglon): string {
    return r.tipo === 'producto' ? r.producto.nombre : r.promo.nombre;
  }

  precio(r: Renglon): number {
    if (r.tipo === 'promo') return r.promo.precio;
    return r.porCaja ? (r.producto.precioCaja ?? r.producto.precio) : r.producto.precio;
  }

  /** Cuántas unidades de stock ocupa cada renglón (la caja suma todas sus unidades). */
  unidadesDe(r: Renglon): number {
    return r.tipo === 'producto' && r.porCaja ? (r.producto.unidadesPorCaja ?? 1) : 1;
  }

  /** Si el renglón se puede pasar a caja o a unidad suelta. */
  tieneCaja(r: Renglon): boolean {
    return r.tipo === 'producto' && !!r.producto.unidadesPorCaja && r.producto.unidadesPorCaja > 1
      && r.producto.precioCaja != null;
  }

  unidadesCaja(r: Renglon): number | null {
    return r.tipo === 'producto' ? r.producto.unidadesPorCaja : null;
  }

  clave(r: Renglon): string {
    return r.tipo === 'producto' ? `p${r.producto.id}${r.porCaja ? 'c' : 'u'}` : `c${r.promo.id}`;
  }

  /** "2 × Alfajor + 1 × Gaseosa" */
  contenido(p: Promocion): string {
    return p.items.map(i => `${i.cantidad} × ${i.productoNombre}`).join(' + ');
  }

  // ---------- acciones ----------

  /** Enter en el buscador: si es un código de barras exacto, agrega el producto directo. */
  alPresionarEnter(): void {
    const texto = this.busqueda().trim();
    if (!texto) return;
    const porCodigo = this.productos().find(p => p.codigoBarras === texto);
    if (porCodigo) {
      this.agregar(porCodigo);
      return;
    }
    const porCodigoCaja = this.productos().find(p => p.codigoBarrasCaja === texto);
    if (porCodigoCaja) {
      this.agregar(porCodigoCaja, true);
      return;
    }
    const resultados = this.filtrados();
    if (resultados.length === 1 && this.promosFiltradas().length === 0) {
      this.agregar(resultados[0]);
      return;
    }
    if (/^\d{4,}$/.test(texto)) {
      // puede ser un código que no está en la lista cargada: preguntarle al backend
      this.productosService.porCodigo(texto).subscribe({
        next: p => this.agregar(p, p.codigoBarrasCaja === texto),
        error: err => { this.error.set(mensajeDeError(err)); this.limpiarBuscador(); },
      });
    }
  }

  agregar(producto: Producto, porCaja = false): void {
    if (porCaja && (!producto.unidadesPorCaja || producto.precioCaja == null)) return;
    this.sumarAlCarrito(r => r.tipo === 'producto' && r.producto.id === producto.id && r.porCaja === porCaja,
      { tipo: 'producto', producto, cantidad: 1, porCaja });
  }

  agregarPromo(promo: Promocion): void {
    this.sumarAlCarrito(r => r.tipo === 'promo' && r.promo.id === promo.id,
      { tipo: 'promo', promo, cantidad: 1 });
  }

  cambiarCantidad(renglon: Renglon, cantidad: number): void {
    // las promociones y las cajas se venden enteras
    if (renglon.tipo === 'promo' || renglon.porCaja) cantidad = Math.floor(cantidad);
    if (!(cantidad > 0)) {
      this.quitar(renglon);
      return;
    }
    this.carrito.update(c => c.map(r => r === renglon ? { ...r, cantidad } : r));
  }

  /** Pasa el renglón de unidad suelta a caja (o al revés), juntándolo si ya había uno igual. */
  cambiarPresentacion(renglon: Renglon, porCaja: boolean): void {
    if (renglon.tipo !== 'producto' || renglon.porCaja === porCaja) return;
    if (porCaja && !this.tieneCaja(renglon)) return;
    const cantidad = renglon.cantidad;
    const productoId = renglon.producto.id;
    this.carrito.update(c => {
      const sin = c.filter(x => x !== renglon);
      const i = sin.findIndex(x => x.tipo === 'producto' && x.producto.id === productoId && x.porCaja === porCaja);
      if (i >= 0) {
        const copia = [...sin];
        const existente = copia[i];
        if (existente.tipo === 'producto') copia[i] = { ...existente, cantidad: existente.cantidad + cantidad };
        return copia;
      }
      return [...sin, { ...renglon, porCaja }];
    });
  }

  quitar(renglon: Renglon): void {
    this.carrito.update(c => c.filter(r => r !== renglon));
  }

  /**
   * Atajos de teclado (funcionan aunque el cursor esté en el buscador):
   * F2 cobrar · F4 siguiente método de pago · F6 "paga con" · F9 vaciar el carrito · Esc limpiar la búsqueda.
   */
  @HostListener('document:keydown', ['$event'])
  atajo(e: KeyboardEvent): void {
    // si hay un cuadro abierto encima (confirmaciones, etc.), los atajos no se usan
    if (document.querySelector('.modal-fondo')) return;
    switch (e.key) {
      case 'F2':
        e.preventDefault();
        this.cobrar();
        break;
      case 'F4': {
        e.preventDefault();
        const i = this.metodos.findIndex(m => m.valor === this.metodo());
        this.metodo.set(this.metodos[(i + 1) % this.metodos.length].valor);
        break;
      }
      case 'F6':
        e.preventDefault();
        if (this.metodo() === 'EFECTIVO') {
          document.getElementById('pagaCon')?.focus();
        } else {
          this.metodo.set('EFECTIVO');
          // el campo aparece recién cuando Angular vuelve a dibujar
          afterNextRender(() => document.getElementById('pagaCon')?.focus(), { injector: this.injector });
        }
        break;
      case 'F9':
        e.preventDefault();
        if (this.carrito().length) this.vaciar();
        break;
      case 'Escape':
        this.limpiarBuscador();
        break;
    }
  }

  /** En el celular la venta queda abajo de los productos. */
  irALaVenta(): void {
    this.seccionVenta()?.nativeElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }

  vaciar(): void {
    this.carrito.set([]);
    this.pagaCon.set(null);
    this.error.set('');
    this.aviso.set('');
    this.enfocarBuscador();
  }

  cobrar(): void {
    if (!this.puedeCobrar()) return;
    this.cobrando.set(true);
    this.error.set('');
    const vuelto = this.vuelto();
    const pagaCon = this.metodo() === 'EFECTIVO' ? this.pagaCon() : null;
    const items: NuevaVenta['items'] = [];
    const promociones: NuevaVenta['promociones'] = [];
    for (const r of this.carrito()) {
      if (r.tipo === 'producto') items.push({ productoId: r.producto.id, cantidad: r.cantidad, porCaja: r.porCaja });
      else promociones.push({ promocionId: r.promo.id, cantidad: r.cantidad });
    }
    this.ventasService.registrar({ metodoPago: this.metodo(), items, promociones }).subscribe({
      next: venta => {
        this.ultimaVenta.set({ venta, pagaCon, vuelto });
        if (this.tickets.configuracion().imprimirAlCobrar) this.tickets.imprimir(venta, pagaCon, vuelto);
        this.carrito.set([]);
        this.pagaCon.set(null);
        this.metodo.set('EFECTIVO');
        this.cobrando.set(false);
        this.aviso.set('');
        borrarBorrador(this.claveBorrador);
        this.cargarCatalogo(); // el stock cambió
        this.enfocarBuscador();
      },
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cobrando.set(false);
        this.cargarCatalogo(); // por si el stock cambió desde otra caja
      },
    });
  }

  private sumarAlCarrito(esElMismo: (r: Renglon) => boolean, nuevo: Renglon): void {
    this.error.set('');
    this.ultimaVenta.set(null);
    const enCarrito = this.carrito().find(esElMismo);
    if (enCarrito) {
      this.cambiarCantidad(enCarrito, enCarrito.cantidad + 1);
    } else {
      this.carrito.update(c => [...c, nuevo]);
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

  private cargarCatalogo(): void {
    forkJoin({
      productos: this.productosService.listar('', true),
      promociones: this.promocionesService.listar(true),
    }).subscribe({
      next: ({ productos, promociones }) => {
        this.productos.set(productos);
        this.promociones.set(promociones);
        if (this.borradorPendiente) {
          const pendiente = this.borradorPendiente;
          this.borradorPendiente = null;
          this.restaurarCarrito(pendiente, productos, promociones);
        }
        // recién ahora tiene sentido guardar: ya se intentó recuperar lo anterior
        this.puedeGuardar = true;
      },
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  /** Vuelve a armar el carrito con los productos y precios actuales. */
  private restaurarCarrito(borrador: BorradorVenta, productos: Producto[], promociones: Promocion[]): void {
    const renglones: Renglon[] = [];
    let faltan = 0;
    for (const item of borrador.items ?? []) {
      const cantidad = Number(item.cantidad);
      if (!(cantidad > 0)) {
        faltan++;
        continue;
      }
      if (item.tipo === 'producto') {
        const producto = productos.find(p => p.id === item.id);
        const porCaja = !!producto && item.porCaja === true && !!producto.unidadesPorCaja && producto.precioCaja != null;
        const cant = porCaja ? Math.floor(cantidad) : cantidad;
        if (producto && cant > 0) renglones.push({ tipo: 'producto', producto, cantidad: cant, porCaja });
        else faltan++;
      } else {
        const promo = promociones.find(p => p.id === item.id);
        if (promo) renglones.push({ tipo: 'promo', promo, cantidad: Math.floor(cantidad) });
        else faltan++;
      }
    }
    if (!renglones.length) {
      borrarBorrador(this.claveBorrador);
      return;
    }
    this.carrito.set(renglones);
    const cuantos = renglones.length === 1 ? '1 artículo' : `${renglones.length} artículos`;
    this.aviso.set(`Recuperé ${cuantos} que estabas cargando.`
      + (faltan ? ` No pude recuperar ${faltan} que ya no ${faltan === 1 ? 'está disponible' : 'están disponibles'}.` : ''));
  }

  private enfocarBuscador(): void {
    setTimeout(() => this.buscador()?.nativeElement.focus());
  }
}
