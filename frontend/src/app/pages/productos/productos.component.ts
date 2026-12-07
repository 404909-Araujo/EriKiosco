import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DecimalPipe, PercentPipe } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Producto, Proveedor, ResultadoImportacion, stockEnCajas } from '../../core/models';
import { ProductoForm, ProductosService } from '../../core/services/productos.service';
import { ProveedoresService } from '../../core/services/proveedores.service';
import { mensajeDeError } from '../../core/errores';
import { borrarBorrador, guardarBorrador, leerBorrador } from '../../core/borrador';
import { AuthService } from '../../core/auth.service';
import { PromocionesComponent } from './promociones.component';
import { ActualizarPreciosComponent } from './actualizar-precios.component';
import { ImportarProductosComponent } from './importar-productos.component';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

/** Lo que se guarda del formulario de producto nuevo (mismos campos que el form). */
type BorradorProducto = {
  nombre: string;
  categoria: string;
  codigoBarras: string;
  precio: number;
  costo: number | null;
  unidadesPorCaja: number | null;
  precioCaja: number | null;
  codigoBarrasCaja: string;
  stockActual: number;
  stockMinimo: number;
  idProveedor: number;
};

@Component({
  selector: 'app-productos',
  imports: [TablaTarjetasDirective, ReactiveFormsModule, FormsModule, CurrencyPipe, DecimalPipe, PercentPipe, PromocionesComponent, ActualizarPreciosComponent, ImportarProductosComponent],
  templateUrl: './productos.component.html',
})
export class ProductosComponent implements OnInit {
  private productosService = inject(ProductosService);
  private proveedoresService = inject(ProveedoresService);
  private auth = inject(AuthService);

  readonly stockEnCajas = stockEnCajas;

  productos = signal<Producto[]>([]);
  proveedores = signal<Proveedor[]>([]);
  buscar = signal('');
  soloStockBajo = signal(false);
  pestana = signal<'productos' | 'promociones'>('productos');
  error = signal('');
  aviso = signal('');
  actualizandoPrecios = signal(false);
  importando = signal(false);
  errorModal = signal('');
  guardando = signal(false);
  borradorRestaurado = signal(false);

  /** null = modal cerrado; 'nuevo' o el producto que se edita. */
  editando = signal<Producto | 'nuevo' | null>(null);

  form = inject(FormBuilder).nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    categoria: ['', [Validators.required, Validators.maxLength(60)]],
    codigoBarras: ['', Validators.maxLength(50)],
    precio: [0, [Validators.required, Validators.min(0)]],
    costo: [null as number | null, Validators.min(0)],
    unidadesPorCaja: [null as number | null, Validators.min(2)],
    precioCaja: [null as number | null, Validators.min(0)],
    codigoBarrasCaja: ['', Validators.maxLength(50)],
    stockActual: [0, [Validators.required, Validators.min(0)]],
    stockMinimo: [0, [Validators.required, Validators.min(0)]],
    idProveedor: [0, [Validators.required, Validators.min(1)]],
  });

  visibles = computed(() => {
    const texto = this.buscar().trim().toLowerCase();
    return this.productos().filter(p =>
      (!texto || p.nombre.toLowerCase().includes(texto) || p.categoria.toLowerCase().includes(texto) || (p.codigoBarras ?? '').includes(texto))
      && (!this.soloStockBajo() || (p.activo && p.stockActual <= p.stockMinimo)));
  });
  cantidadStockBajo = computed(() => this.productos().filter(p => p.activo && p.stockActual <= p.stockMinimo).length);

  /** Cada usuario ve su propio borrador de producto nuevo en este equipo. */
  private get claveBorrador(): string {
    return `producto-nuevo-${this.auth.usuario()?.id ?? 'anon'}`;
  }

  ngOnInit(): void {
    this.cargar();
    this.proveedoresService.listar().subscribe({ next: p => this.proveedores.set(p), error: e => this.error.set(mensajeDeError(e)) });
    this.form.valueChanges.subscribe(() => {
      if (this.editando() === 'nuevo') guardarBorrador(this.claveBorrador, this.form.getRawValue());
    });
  }

  cargar(): void {
    this.productosService.listar().subscribe({
      next: p => this.productos.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  nombreProveedor(id: number): string {
    return this.proveedores().find(p => p.id === id)?.nombre ?? '';
  }

  nuevo(): void {
    this.form.reset({
      nombre: '', categoria: '', codigoBarras: '', precio: 0, costo: null,
      unidadesPorCaja: null, precioCaja: null, codigoBarrasCaja: '',
      stockActual: 0, stockMinimo: 0, idProveedor: 0,
    });
    const guardado = leerBorrador<BorradorProducto>(this.claveBorrador);
    if (guardado) this.form.patchValue(guardado);
    this.borradorRestaurado.set(guardado != null);
    this.errorModal.set('');
    this.editando.set('nuevo');
  }

  /** Cierra el modal; si era un producto nuevo sin guardar, descarta el borrador. */
  cerrar(): void {
    if (this.editando() === 'nuevo') borrarBorrador(this.claveBorrador);
    this.editando.set(null);
    this.errorModal.set('');
  }

  editar(p: Producto): void {
    this.borradorRestaurado.set(false);
    this.form.reset({
      ...p,
      codigoBarras: p.codigoBarras ?? '',
      unidadesPorCaja: p.unidadesPorCaja ?? null,
      precioCaja: p.precioCaja ?? null,
      codigoBarrasCaja: p.codigoBarrasCaja ?? '',
    });
    this.errorModal.set('');
    this.editando.set(p);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const valores = this.form.getRawValue();
    const unidades = valores.unidadesPorCaja ?? null;
    if (unidades != null && (unidades < 2 || valores.precioCaja == null || valores.precioCaja <= 0)) {
      this.errorModal.set('Para vender por caja cargá al menos 2 unidades y el precio de la caja');
      return;
    }
    const datos: ProductoForm = {
      ...valores,
      codigoBarras: valores.codigoBarras.trim() || null,
      unidadesPorCaja: unidades,
      precioCaja: unidades == null ? null : valores.precioCaja,
      codigoBarrasCaja: unidades == null ? null : (valores.codigoBarrasCaja.trim() || null),
    };
    const actual = this.editando();
    const pedido = actual === 'nuevo' || actual === null
      ? this.productosService.crear(datos)
      : this.productosService.actualizar(actual.id, datos);

    this.guardando.set(true);
    pedido.subscribe({
      next: () => {
        if (actual === 'nuevo') borrarBorrador(this.claveBorrador);
        this.editando.set(null);
        this.guardando.set(false);
        this.cargar();
      },
      error: err => { this.errorModal.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  preciosActualizados(cantidad: number): void {
    this.actualizandoPrecios.set(false);
    this.aviso.set(`Se actualizó el precio de ${cantidad} ${cantidad === 1 ? 'producto' : 'productos'}.`);
    this.cargar();
  }

  productosImportados(r: ResultadoImportacion): void {
    this.importando.set(false);
    const n = (x: number, uno: string, varios: string) => `${x} ${x === 1 ? uno : varios}`;
    this.aviso.set(`Importación lista: ${n(r.altas, 'producto nuevo', 'productos nuevos')} y ${n(r.actualizaciones, 'actualizado', 'actualizados')}.`);
    this.cargar();
  }

  cambiarEstado(p: Producto): void {
    this.productosService.cambiarEstado(p.id, !p.activo).subscribe({
      next: () => this.cargar(),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  /** Cuánto se le suma al costo: (precio - costo) / costo. null si no hay costo. */
  recargo(precio: number | null, costo: number | null): number | null {
    return costo && precio != null ? (precio - costo) / costo : null;
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.touched && c.invalid;
  }
}
