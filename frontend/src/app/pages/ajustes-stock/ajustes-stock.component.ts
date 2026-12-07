import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import {
  AjusteStock,
  MOTIVOS_AJUSTE_STOCK,
  MotivoAjusteStock,
  Producto,
  nombreMotivoAjuste,
  stockEnCajas,
} from '../../core/models';
import { AjustesStockService } from '../../core/services/ajustes-stock.service';
import { ProductosService } from '../../core/services/productos.service';
import { mensajeDeError } from '../../core/errores';
import { hoy } from '../../core/fechas';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';
import { ConfirmacionComponent } from '../../core/confirmacion.component';

/** Descuenta stock sin venta: consumo propio, rotura o vencimiento. No mueve la caja. */
@Component({
  selector: 'app-ajustes-stock',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, DecimalPipe, ConfirmacionComponent],
  templateUrl: './ajustes-stock.component.html',
})
export class AjustesStockComponent implements OnInit {
  private ajustesService = inject(AjustesStockService);
  private productosService = inject(ProductosService);

  readonly motivos = MOTIVOS_AJUSTE_STOCK;
  readonly nombreMotivo = nombreMotivoAjuste;
  readonly stockEnCajas = stockEnCajas;

  productos = signal<Producto[]>([]);
  ajustes = signal<AjusteStock[]>([]);
  fecha = signal(hoy());

  // formulario
  productoId = signal<number | null>(null);
  cantidad = signal<number | null>(null);
  motivo = signal<MotivoAjusteStock>('CONSUMO_PROPIO');
  detalle = signal('');

  guardando = signal(false);
  error = signal('');
  aviso = signal('');
  anulando = signal<AjusteStock | null>(null);
  procesando = signal(false);

  productosActivos = computed(() => this.productos().filter(p => p.activo));
  productoElegido = computed(() => this.productos().find(p => p.id === this.productoId()) ?? null);
  totalDia = computed(() => this.ajustes().reduce((s, a) => s + (a.valorTotal ?? 0), 0));
  valida = computed(() => {
    const producto = this.productoElegido();
    const cantidad = this.cantidad() ?? 0;
    return producto != null && cantidad > 0 && cantidad <= producto.stockActual;
  });

  ngOnInit(): void {
    this.cargarProductos();
    this.cargar();
  }

  cargarProductos(): void {
    this.productosService.listar('', true).subscribe({
      next: p => this.productos.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  cargar(): void {
    this.ajustesService.listar(this.fecha()).subscribe({
      next: a => this.ajustes.set(a),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  elegirProducto(id: number | null): void {
    this.productoId.set(id);
    this.cantidad.set(null);
  }

  registrar(): void {
    const producto = this.productoElegido();
    if (!this.valida() || !producto) {
      this.error.set('Elegí un producto y una cantidad mayor a 0 que no supere el stock');
      return;
    }
    this.guardando.set(true);
    this.error.set('');
    this.ajustesService.registrar({
      productoId: producto.id,
      cantidad: this.cantidad()!,
      motivo: this.motivo(),
      detalle: this.detalle().trim() || null,
    }).subscribe({
      next: a => {
        this.aviso.set(`Se descontaron ${a.cantidad} × ${a.productoNombre} del stock`
          + (a.valorTotal != null ? ` (valor al costo ${a.valorTotal.toLocaleString('es-AR', { style: 'currency', currency: 'ARS' })}).` : '.')
          + ' La caja no se movió.');
        this.productoId.set(null);
        this.cantidad.set(null);
        this.detalle.set('');
        this.guardando.set(false);
        this.cargarProductos();
        this.cargar();
      },
      error: err => { this.error.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  anular(a: AjusteStock): void {
    this.error.set('');
    this.anulando.set(a);
  }

  confirmarAnulacion(): void {
    const a = this.anulando();
    if (!a) return;
    this.procesando.set(true);
    this.ajustesService.anular(a.id).subscribe({
      next: () => {
        this.cerrarConfirmacion();
        this.aviso.set(`Ajuste #${a.id} anulado: ${a.cantidad} × ${a.productoNombre} volvieron al stock.`);
        this.cargarProductos();
        this.cargar();
      },
      error: err => { this.cerrarConfirmacion(); this.error.set(mensajeDeError(err)); },
    });
  }

  cerrarConfirmacion(): void {
    this.anulando.set(null);
    this.procesando.set(false);
  }
}
