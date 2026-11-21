import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Proveedor } from '../../core/models';
import { ProveedorForm, ProveedoresService } from '../../core/services/proveedores.service';
import { mensajeDeError } from '../../core/errores';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

@Component({
  selector: 'app-proveedores',
  imports: [TablaTarjetasDirective, ReactiveFormsModule],
  templateUrl: './proveedores.component.html',
})
export class ProveedoresComponent implements OnInit {
  private proveedoresService = inject(ProveedoresService);

  proveedores = signal<Proveedor[]>([]);
  editando = signal<Proveedor | 'nuevo' | null>(null);
  error = signal('');
  errorModal = signal('');
  guardando = signal(false);

  form = inject(FormBuilder).nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    telefono: ['', [Validators.required, Validators.maxLength(50)]],
    email: ['', [Validators.email, Validators.maxLength(50)]],
    direccion: ['', Validators.maxLength(60)],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.proveedoresService.listar().subscribe({
      next: p => this.proveedores.set(p),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  nuevo(): void {
    this.form.reset({ nombre: '', telefono: '', email: '', direccion: '' });
    this.errorModal.set('');
    this.editando.set('nuevo');
  }

  editar(p: Proveedor): void {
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
      next: () => { this.editando.set(null); this.guardando.set(false); this.cargar(); },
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
