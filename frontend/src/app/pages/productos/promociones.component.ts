import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Producto, Promocion } from '../../core/models';
import { PromocionForm, PromocionesService } from '../../core/services/promociones.service';
import { mensajeDeError } from '../../core/errores';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

interface RenglonPromo {
  productoId: number | null;
  cantidad: number | null;
}

/** Pestaña "Promociones" de la pantalla de productos: lista y alta/edición de combos. */
@Component({
  selector: 'app-promociones',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, DecimalPipe],
  templateUrl: './promociones.component.html',
})
export class PromocionesComponent implements OnInit {
  private promocionesService = inject(PromocionesService);

  /** Los productos ya cargados por la pantalla de productos (para armar el combo). */
  productos = input.required<Producto[]>();

  promociones = signal<Promocion[]>([]);
  error = signal('');
  errorModal = signal('');
  guardando = signal(false);

  /** null = modal cerrado; 'nueva' o la promoción que se edita. */
  editando = signal<Promocion | 'nueva' | null>(null);

  // formulario
  nombre = signal('');
  precio = signal<number | null>(null);
  /** Si está tildado, se pueden cargar fechas; si no, la promo no vence. */
  vencimiento = signal(false);
  fechaDesde = signal('');
  fechaHasta = signal('');
  /** Si está tildado, deja de ofrecerse cuando no queda stock para armarla. */
  cortaAlAgotarStock = signal(false);
  renglones = signal<RenglonPromo[]>([]);

  productosActivos = computed(() => this.productos().filter(p => p.activo));

  /** Lo que costarían los productos elegidos comprados sueltos. */
  precioRegular = computed(() => this.renglones().reduce((suma, r) => {
    const producto = this.productos().find(p => p.id === r.productoId);
    return suma + (producto?.precio ?? 0) * (r.cantidad ?? 0);
  }, 0));
  ahorro = computed(() => this.precioRegular() - (this.precio() ?? 0));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.promocionesService.listar().subscribe({
      next: p => this.promociones.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  nueva(): void {
    this.nombre.set('');
    this.precio.set(null);
    this.vencimiento.set(false);
    this.fechaDesde.set('');
    this.fechaHasta.set('');
    this.cortaAlAgotarStock.set(false);
    this.renglones.set([{ productoId: null, cantidad: 1 }]);
    this.errorModal.set('');
    this.editando.set('nueva');
  }

  editar(p: Promocion): void {
    this.nombre.set(p.nombre);
    this.precio.set(p.precio);
    this.vencimiento.set(!!p.fechaDesde || !!p.fechaHasta);
    this.fechaDesde.set(p.fechaDesde ?? '');
    this.fechaHasta.set(p.fechaHasta ?? '');
    this.cortaAlAgotarStock.set(p.cortaAlAgotarStock);
    this.renglones.set(p.items.map(i => ({ productoId: i.productoId, cantidad: i.cantidad })));
    this.errorModal.set('');
    this.editando.set(p);
  }

  /** Al destildar "Tiene vencimiento" se descartan las fechas cargadas. */
  cambiarVencimiento(tiene: boolean): void {
    this.vencimiento.set(tiene);
    if (!tiene) {
      this.fechaDesde.set('');
      this.fechaHasta.set('');
    }
  }

  agregarRenglon(): void {
    this.renglones.update(r => [...r, { productoId: null, cantidad: 1 }]);
  }

  quitarRenglon(i: number): void {
    this.renglones.update(r => r.filter((_, idx) => idx !== i));
  }

  actualizar(i: number, campo: keyof RenglonPromo, valor: unknown): void {
    const numero = valor === '' || valor === null ? null : Number(valor);
    this.renglones.update(r => r.map((x, idx) => idx === i ? { ...x, [campo]: numero } : x));
  }

  /** Un producto no puede estar dos veces en la misma promoción. */
  yaElegido(productoId: number, renglonActual: number): boolean {
    return this.renglones().some((r, idx) => idx !== renglonActual && r.productoId === productoId);
  }

  guardar(): void {
    const problema = this.validar();
    if (problema) {
      this.errorModal.set(problema);
      return;
    }
    const datos: PromocionForm = {
      nombre: this.nombre().trim(),
      precio: this.precio()!,
      fechaDesde: this.vencimiento() ? (this.fechaDesde() || null) : null,
      fechaHasta: this.vencimiento() ? (this.fechaHasta() || null) : null,
      cortaAlAgotarStock: this.cortaAlAgotarStock(),
      items: this.renglones().map(r => ({ productoId: r.productoId!, cantidad: r.cantidad! })),
    };
    const actual = this.editando();
    const pedido = actual === 'nueva' || actual === null
      ? this.promocionesService.crear(datos)
      : this.promocionesService.actualizar(actual.id, datos);

    this.guardando.set(true);
    pedido.subscribe({
      next: () => { this.editando.set(null); this.guardando.set(false); this.cargar(); },
      error: err => { this.errorModal.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  cambiarEstado(p: Promocion): void {
    this.promocionesService.cambiarEstado(p.id, !p.activo).subscribe({
      next: () => this.cargar(),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  /** Texto corto con el contenido del combo: "2 × Alfajor + 1 × Gaseosa". */
  contenido(p: Promocion): string {
    return p.items.map(i => `${i.cantidad} × ${i.productoNombre}`).join(' + ');
  }

  private validar(): string {
    if (!this.nombre().trim()) return 'Ponele un nombre a la promoción';
    if (this.precio() == null || this.precio()! <= 0) return 'El precio promocional tiene que ser mayor a 0';
    if (!this.renglones().length) return 'Agregá al menos un producto';
    if (this.renglones().some(r => r.productoId == null || (r.cantidad ?? 0) <= 0)) {
      return 'Completá el producto y la cantidad (mayor a 0) de cada renglón';
    }
    if (this.vencimiento() && this.fechaDesde() && this.fechaHasta() && this.fechaDesde() > this.fechaHasta()) {
      return "La fecha 'desde' no puede ser posterior a 'hasta'";
    }
    return '';
  }
}
