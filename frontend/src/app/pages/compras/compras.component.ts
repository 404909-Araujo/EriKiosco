import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { Compra, Producto, Proveedor } from '../../core/models';
import { ComprasService } from '../../core/services/compras.service';
import { ProductosService } from '../../core/services/productos.service';
import { ProveedoresService } from '../../core/services/proveedores.service';
import { mensajeDeError } from '../../core/errores';
import { ConfirmacionComponent } from '../../core/confirmacion.component';
import { hoy } from '../../core/fechas';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

interface RenglonCompra {
  productoId: number | null;
  cantidad: number | null;
  precioUnitario: number | null;
}

@Component({
  selector: 'app-compras',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, DecimalPipe, ConfirmacionComponent],
  templateUrl: './compras.component.html',
})
export class ComprasComponent implements OnInit {
  private comprasService = inject(ComprasService);
  private productosService = inject(ProductosService);
  private proveedoresService = inject(ProveedoresService);
  auth = inject(AuthService);

  proveedores = signal<Proveedor[]>([]);
  productos = signal<Producto[]>([]);
  compras = signal<Compra[]>([]);
  fecha = signal(hoy());

  // formulario de nueva compra
  proveedorId = signal<number | null>(null);
  renglones = signal<RenglonCompra[]>([this.renglonVacio()]);
  pagadaConCaja = signal(false);

  guardando = signal(false);
  error = signal('');
  aviso = signal('');
  /** Compra que se está por anular (mientras se muestra el cuadro de confirmación). */
  anulando = signal<Compra | null>(null);
  procesando = signal(false);

  proveedoresActivos = computed(() => this.proveedores().filter(p => p.activo));
  totalNueva = computed(() => this.renglones().reduce((s, r) => s + (r.cantidad ?? 0) * (r.precioUnitario ?? 0), 0));
  totalDia = computed(() => this.compras().reduce((s, c) => s + c.total, 0));
  valida = computed(() => this.proveedorId() != null && this.renglones().length > 0
    && this.renglones().every(r => r.productoId != null && (r.cantidad ?? 0) > 0 && (r.precioUnitario ?? -1) >= 0));

  ngOnInit(): void {
    this.proveedoresService.listar().subscribe({ next: p => this.proveedores.set(p), error: e => this.error.set(mensajeDeError(e)) });
    this.productosService.listar('', true).subscribe({ next: p => this.productos.set(p), error: e => this.error.set(mensajeDeError(e)) });
    this.cargar();
  }

  cargar(): void {
    this.comprasService.listar(this.fecha()).subscribe({
      next: c => this.compras.set(c),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  agregarRenglon(): void {
    this.renglones.update(r => [...r, this.renglonVacio()]);
  }

  quitarRenglon(i: number): void {
    this.renglones.update(r => r.filter((_, idx) => idx !== i));
  }

  actualizar(i: number, campo: keyof RenglonCompra, valor: unknown): void {
    const numero = valor === '' || valor === null ? null : Number(valor);
    this.renglones.update(r => r.map((x, idx) => {
      if (idx !== i) return x;
      const nuevo = { ...x, [campo]: numero };
      // al elegir el producto se propone su último costo (se puede cambiar)
      if (campo === 'productoId' && x.precioUnitario === null) {
        nuevo.precioUnitario = this.productos().find(p => p.id === numero)?.costo ?? null;
      }
      return nuevo;
    }));
  }

  registrar(): void {
    if (!this.valida()) {
      this.error.set('Completá el proveedor y todos los renglones (producto, cantidad mayor a 0 y precio)');
      return;
    }
    this.guardando.set(true);
    this.error.set('');
    this.comprasService.registrar({
      proveedorId: this.proveedorId()!,
      pagadaConCaja: this.pagadaConCaja(),
      items: this.renglones().map(r => ({ productoId: r.productoId!, cantidad: r.cantidad!, precioUnitario: r.precioUnitario! })),
    }).subscribe({
      next: c => {
        this.aviso.set(`Compra #${c.id} registrada por ${c.total.toLocaleString('es-AR', { style: 'currency', currency: 'ARS' })}. El stock se actualizó`
          + (c.pagadaConCaja ? ' y el pago se descontó de la caja.' : '.'));
        this.pagadaConCaja.set(false);
        this.proveedorId.set(null);
        this.renglones.set([this.renglonVacio()]);
        this.guardando.set(false);
        this.fecha.set(hoy());
        this.cargar();
      },
      error: err => { this.error.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  /** Pide confirmación antes de anular (se muestra un cuadro en la página). */
  anular(c: Compra): void {
    this.error.set('');
    this.anulando.set(c);
  }

  confirmarAnulacion(): void {
    const c = this.anulando();
    if (!c) return;
    this.procesando.set(true);
    this.comprasService.anular(c.id).subscribe({
      next: () => { this.cerrarConfirmacion(); this.aviso.set(`Compra #${c.id} anulada`); this.cargar(); },
      error: err => { this.cerrarConfirmacion(); this.error.set(mensajeDeError(err)); },
    });
  }

  cerrarConfirmacion(): void {
    this.anulando.set(null);
    this.procesando.set(false);
  }

  private renglonVacio(): RenglonCompra {
    return { productoId: null, cantidad: null, precioUnitario: null };
  }
}
