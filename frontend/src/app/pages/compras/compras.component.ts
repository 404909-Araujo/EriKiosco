import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import {
  Compra, Detalle, FORMAS_PAGO_COMPRA, FormaPagoCompra, Producto, Proveedor,
  nombreFormaPagoCompra, stockEnCajas, textoCantidad,
} from '../../core/models';
import { ComprasService } from '../../core/services/compras.service';
import { ProductosService } from '../../core/services/productos.service';
import { ProveedoresService } from '../../core/services/proveedores.service';
import { mensajeDeError } from '../../core/errores';
import { ConfirmacionComponent } from '../../core/confirmacion.component';
import { hoy } from '../../core/fechas';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';
import { borrarBorrador, guardarBorrador, leerBorrador } from '../../core/borrador';

interface RenglonCompra {
  productoId: number | null;
  cantidad: number | null;
  precioUnitario: number | null;
  /** Si la mercadería llegó en cajas cerradas. */
  porCaja: boolean;
}

interface BorradorCompra {
  proveedorId: number | null;
  formaPago: FormaPagoCompra;
  renglones: RenglonCompra[];
}

@Component({
  selector: 'app-compras',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, ConfirmacionComponent],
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
  formaPago = signal<FormaPagoCompra>('EFECTIVO_CAJA');
  readonly formasPago = FORMAS_PAGO_COMPRA;
  readonly nombreFormaPago = nombreFormaPagoCompra;
  /** Si está tildado, el desplegable muestra productos de todos los proveedores. */
  verTodos = signal(false);

  /** Mientras no se haya restaurado el borrador no se guarda nada (para no pisarlo). */
  private listo = false;

  /** Cada usuario ve su propio borrador en este equipo. */
  private get clave(): string {
    return `compras-${this.auth.usuario()?.id ?? 'anon'}`;
  }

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
    && this.renglones().every(r => r.productoId != null && (r.cantidad ?? 0) > 0 && (r.precioUnitario ?? -1) >= 0
      && (!r.porCaja || (r.cantidad ?? 0) % 1 === 0)));

  /**
   * Productos que se ofrecen en los renglones: los del proveedor elegido.
   * Los que ya estaban cargados se siguen mostrando aunque el proveedor haya cambiado.
   */
  productosDisponibles = computed(() => {
    const proveedor = this.proveedorId();
    if (proveedor == null || this.verTodos()) return this.productos();
    const elegidos = new Set(this.renglones().map(r => r.productoId).filter((id): id is number => id != null));
    return this.productos().filter(p => p.idProveedor === proveedor || elegidos.has(p.id));
  });

  constructor() {
    // Guarda el borrador cada vez que cambia el formulario, así no se pierde al cambiar de pantalla.
    effect(() => {
      if (!this.listo) return;
      const borrador: BorradorCompra = {
        proveedorId: this.proveedorId(),
        formaPago: this.formaPago(),
        renglones: this.renglones(),
      };
      if (!this.hayAlgo(borrador)) {
        borrarBorrador(this.clave);
        return;
      }
      guardarBorrador(this.clave, borrador);
    });
  }

  ngOnInit(): void {
    this.restaurarBorrador();
    this.listo = true;
    this.proveedoresService.listar().subscribe({ next: p => this.proveedores.set(p), error: e => this.error.set(mensajeDeError(e)) });
    this.productosService.listar('', true).subscribe({
      next: p => { this.productos.set(p); this.quitarProductosInexistentes(); },
      error: e => this.error.set(mensajeDeError(e)),
    });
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

  /** Al cambiar de proveedor se vuelve a filtrar la lista de productos. */
  cambiarProveedor(id: number | null): void {
    this.proveedorId.set(id);
    this.verTodos.set(false);
  }

  /** Descarta el borrador y deja el formulario vacío. */
  descartar(): void {
    this.proveedorId.set(null);
    this.formaPago.set('EFECTIVO_CAJA');
    this.renglones.set([this.renglonVacio()]);
    this.aviso.set('');
    this.error.set('');
    borrarBorrador(this.clave);
  }

  actualizar(i: number, campo: keyof RenglonCompra, valor: unknown): void {
    const numero = valor === '' || valor === null ? null : Number(valor);
    this.renglones.update(r => r.map((x, idx) => {
      if (idx !== i) return x;
      const nuevo = { ...x, [campo]: numero };
      // al elegir el producto se propone su último costo (se puede cambiar)
      if (campo === 'productoId') {
        nuevo.porCaja = false;
        if (x.precioUnitario === null) {
          nuevo.precioUnitario = this.productos().find(p => p.id === numero)?.costo ?? null;
        }
      }
      return nuevo;
    }));
  }

  /** Pasa el renglón de unidad suelta a caja (o al revés) y pide el costo de esa presentación. */
  cambiarPresentacion(i: number, porCaja: boolean): void {
    const renglon = this.renglones()[i];
    const producto = this.productos().find(p => p.id === renglon?.productoId);
    if (!producto) return;
    if (porCaja && (!producto.unidadesPorCaja || producto.unidadesPorCaja < 2 || producto.precioCaja == null)) return;
    this.renglones.update(rs => rs.map((r, idx) => idx === i
      ? { ...r, porCaja, precioUnitario: null }
      : r));
  }

  tieneCaja(r: RenglonCompra): boolean {
    const producto = this.productos().find(p => p.id === r.productoId);
    return !!producto && !!producto.unidadesPorCaja && producto.unidadesPorCaja > 1 && producto.precioCaja != null;
  }

  unidadesCaja(r: RenglonCompra): number | null {
    return this.productos().find(p => p.id === r.productoId)?.unidadesPorCaja ?? null;
  }

  textoProducto(p: Producto): string {
    const cajas = stockEnCajas(p.stockActual, p.unidadesPorCaja);
    return `${p.nombre} (stock ${p.stockActual}${cajas ? ' · ' + cajas : ''})`;
  }

  textoDetalle(d: Detalle): string {
    return textoCantidad(d);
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
      formaPago: this.formaPago(),
      items: this.renglones().map(r => ({
        productoId: r.productoId!, cantidad: r.cantidad!, precioUnitario: r.precioUnitario!, porCaja: r.porCaja,
      })),
    }).subscribe({
      next: c => {
        this.aviso.set(`Compra #${c.id} registrada por ${c.total.toLocaleString('es-AR', { style: 'currency', currency: 'ARS' })}. El stock se actualizó`
          + (c.formaPago === 'EFECTIVO_CAJA' ? ' y el pago se descontó de la caja.' : '.'));
        this.formaPago.set('EFECTIVO_CAJA');
        this.proveedorId.set(null);
        this.verTodos.set(false);
        this.renglones.set([this.renglonVacio()]);
        this.guardando.set(false);
        borrarBorrador(this.clave);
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
    return { productoId: null, cantidad: null, precioUnitario: null, porCaja: false };
  }

  private hayAlgo(b: BorradorCompra): boolean {
    return b.proveedorId != null || b.formaPago !== 'EFECTIVO_CAJA'
      || b.renglones.some(r => r.productoId != null || r.cantidad != null || r.precioUnitario != null);
  }

  /** Recupera lo que se estaba cargando antes de cambiar de pantalla. */
  private restaurarBorrador(): void {
    const borrador = leerBorrador<BorradorCompra>(this.clave);
    if (!borrador) return;
    this.proveedorId.set(borrador.proveedorId ?? null);
    this.formaPago.set(borrador.formaPago ?? 'EFECTIVO_CAJA');
    this.renglones.set(borrador.renglones?.length
      ? borrador.renglones.map(r => ({ ...r, porCaja: r.porCaja === true }))
      : [this.renglonVacio()]);
    this.aviso.set('Recuperé la compra que estabas cargando.');
  }

  /** Si un producto del borrador ya no existe o está inactivo, se saca del formulario. */
  private quitarProductosInexistentes(): void {
    const ids = new Set(this.productos().map(p => p.id));
    const quedan = this.renglones().filter(r => r.productoId == null || ids.has(r.productoId));
    if (quedan.length === this.renglones().length) return;
    this.renglones.set(quedan.length ? quedan : [this.renglonVacio()]);
    this.aviso.set('Algunos productos del borrador ya no están disponibles y los saqué.');
  }
}
