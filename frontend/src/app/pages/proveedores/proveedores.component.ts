import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Proveedor } from '../../core/models';
import { ProveedorForm, ProveedoresService } from '../../core/services/proveedores.service';
import { mensajeDeError } from '../../core/errores';
import { borrarBorrador, guardarBorrador, leerBorrador } from '../../core/borrador';
import { AuthService } from '../../core/auth.service';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

/** Lo que se guarda del formulario de proveedor nuevo (mismos campos que el form). */
type BorradorProveedor = {
  nombre: string;
  telefono: string;
  email: string;
  direccion: string;
};

@Component({
  selector: 'app-proveedores',
  imports: [TablaTarjetasDirective, ReactiveFormsModule],
  templateUrl: './proveedores.component.html',
})
export class ProveedoresComponent implements OnInit {
  private proveedoresService = inject(ProveedoresService);
  private auth = inject(AuthService);

  proveedores = signal<Proveedor[]>([]);
  editando = signal<Proveedor | 'nuevo' | null>(null);
  error = signal('');
  errorModal = signal('');
  guardando = signal(false);
  borradorRestaurado = signal(false);

  form = inject(FormBuilder).nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    telefono: ['', [Validators.required, Validators.maxLength(50)]],
    email: ['', [Validators.email, Validators.maxLength(50)]],
    direccion: ['', Validators.maxLength(60)],
  });

  /** Cada usuario ve su propio borrador de proveedor nuevo en este equipo. */
  private get claveBorrador(): string {
    return `proveedor-nuevo-${this.auth.usuario()?.id ?? 'anon'}`;
  }

  ngOnInit(): void {
    this.cargar();
    this.form.valueChanges.subscribe(() => {
      if (this.editando() === 'nuevo') guardarBorrador(this.claveBorrador, this.form.getRawValue());
    });
  }

  cargar(): void {
    this.proveedoresService.listar().subscribe({
      next: p => this.proveedores.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  nuevo(): void {
    this.form.reset({ nombre: '', telefono: '', email: '', direccion: '' });
    const guardado = leerBorrador<BorradorProveedor>(this.claveBorrador);
    if (guardado) this.form.patchValue(guardado);
    this.borradorRestaurado.set(guardado != null);
    this.errorModal.set('');
    this.editando.set('nuevo');
  }

  /** Cierra el modal; si era un proveedor nuevo sin guardar, descarta el borrador. */
  cerrar(): void {
    if (this.editando() === 'nuevo') borrarBorrador(this.claveBorrador);
    this.editando.set(null);
    this.errorModal.set('');
  }

  editar(p: Proveedor): void {
    this.borradorRestaurado.set(false);
    this.form.reset({ nombre: p.nombre, telefono: p.telefono ?? '', email: p.email ?? '', direccion: p.direccion ?? '' });
    this.errorModal.set('');
    this.editando.set(p);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const v = this.form.getRawValue();
    const datos: ProveedorForm = { ...v, email: v.email.trim() || null, direccion: v.direccion.trim() || null };
    const actual = this.editando();
    const pedido = actual === 'nuevo' || actual === null
      ? this.proveedoresService.crear(datos)
      : this.proveedoresService.actualizar(actual.id, datos);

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

  cambiarEstado(p: Proveedor): void {
    this.proveedoresService.cambiarEstado(p.id, !p.activo).subscribe({
      next: () => this.cargar(),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.touched && c.invalid;
  }
}
