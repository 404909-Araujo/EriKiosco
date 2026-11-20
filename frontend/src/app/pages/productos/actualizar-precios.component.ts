import { Component, computed, inject, input, output, signal } from '@angular/core';
import { CurrencyPipe, PercentPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PrecioNuevo, Producto, Proveedor, REDONDEOS, Redondeo } from '../../core/models';
import { PedidoVistaPrevia, ProductosService } from '../../core/services/productos.service';
import { mensajeDeError } from '../../core/errores';

/**
 * Aumento (o rebaja) de precios en bloque, en dos pasos:
 * 1) se elige porcentaje, redondeo y a qué productos aplica, y se pide la vista previa;
 * 2) se destildan los que no van y se confirma.
 */
@Component({
  selector: 'app-actualizar-precios',
  imports: [FormsModule, CurrencyPipe, PercentPipe],
  templateUrl: './actualizar-precios.component.html',
})
export class ActualizarPreciosComponent {
  private productosService = inject(ProductosService);
  readonly redondeos = REDONDEOS;

  productos = input.required<Producto[]>();
  proveedores = input.required<Proveedor[]>();
  cerrar = output<void>();
  /** Se emite con la cantidad de productos actualizados. */
  aplicado = output<number>();

  porcentaje = signal<number | null>(null);
  redondeo = signal<Redondeo>('DIEZ');
  categoria = signal<string | null>(null);
  idProveedor = signal<number | null>(null);

  /** Resultado de la vista previa y con qué parámetros se pidió (se aplica con esos, no con lo que haya en el formulario). */
  vista = signal<PrecioNuevo[] | null>(null);
  private pedidoDeLaVista: PedidoVistaPrevia | null = null;
  excluidos = signal<Set<number>>(new Set());

  cargando = signal(false);
  error = signal('');

  categorias = computed(() =>
    [...new Set(this.productos().filter(p => p.activo).map(p => p.categoria.trim()))].sort((a, b) => a.localeCompare(b, 'es')));

  elegidos = computed(() => (this.vista() ?? []).filter(r => !this.excluidos().has(r.productoId)));
  todosElegidos = computed(() => this.vista()?.length === this.elegidos().length);

  /** Cualquier cambio en los parámetros invalida la vista previa. */
  cambiar<T>(campo: { set(v: T): void }, valor: T): void {
    campo.set(valor);
    this.vista.set(null);
    this.error.set('');
  }

  verVistaPrevia(): void {
    const porcentaje = this.porcentaje();
    if (porcentaje === null || Number.isNaN(porcentaje)) {
      this.error.set('Ingresá el porcentaje (por ejemplo 15 para subir un 15 %, o -10 para bajar un 10 %)');
      return;
    }
    const pedido: PedidoVistaPrevia = {
      porcentaje, redondeo: this.redondeo(), categoria: this.categoria(), idProveedor: this.idProveedor(),
    };
    this.cargando.set(true);
    this.error.set('');
    this.productosService.vistaPreviaDePrecios(pedido).subscribe({
      next: filas => {
        this.pedidoDeLaVista = pedido;
        this.excluidos.set(new Set());
        this.vista.set(filas);
        this.cargando.set(false);
      },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  alternar(id: number): void {
    this.excluidos.update(s => {
      const nuevo = new Set(s);
      if (!nuevo.delete(id)) nuevo.add(id);
      return nuevo;
    });
  }

  alternarTodos(): void {
    this.excluidos.set(this.todosElegidos() ? new Set((this.vista() ?? []).map(r => r.productoId)) : new Set());
  }

  variacion(r: PrecioNuevo): number | null {
    return r.precioActual > 0 ? (r.precioNuevo - r.precioActual) / r.precioActual : null;
  }

  aplicar(): void {
    const pedido = this.pedidoDeLaVista;
    const elegidos = this.elegidos();
    if (!pedido || !elegidos.length) return;
    this.cargando.set(true);
    this.error.set('');
    this.productosService.aplicarPrecios({
      porcentaje: pedido.porcentaje,
      redondeo: pedido.redondeo,
      productos: elegidos.map(r => ({ productoId: r.productoId, precioActual: r.precioActual })),
    }).subscribe({
      next: filas => { this.cargando.set(false); this.aplicado.emit(filas.length); },
      error: err => {
        // si un precio cambió mientras tanto, la vista previa ya no sirve
        this.error.set(mensajeDeError(err));
        this.vista.set(null);
        this.cargando.set(false);
      },
    });
  }
}
