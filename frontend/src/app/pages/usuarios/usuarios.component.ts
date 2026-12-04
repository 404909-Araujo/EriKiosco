import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { CodigoRecuperacion, Rol, Usuario } from '../../core/models';
import { UsuariosService } from '../../core/services/usuarios.service';
import { mensajeDeError } from '../../core/errores';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

@Component({
  selector: 'app-usuarios',
  imports: [TablaTarjetasDirective, ReactiveFormsModule, DatePipe],
  templateUrl: './usuarios.component.html',
})
export class UsuariosComponent implements OnInit {
  private usuariosService = inject(UsuariosService);
  auth = inject(AuthService);

  usuarios = signal<Usuario[]>([]);
  hayInactivos = computed(() => this.usuarios().some(u => !u.activo));
  editando = signal<Usuario | 'nuevo' | null>(null);
  reseteando = signal<Usuario | null>(null);
  codigoRecuperacion = signal<{ usuario: Usuario; codigo: CodigoRecuperacion } | null>(null);
  copiado = signal(false);
  error = signal('');
  errorModal = signal('');
  aviso = signal('');
  guardando = signal(false);

  private fb = inject(FormBuilder).nonNullable;
  form = this.fb.group({
    nombre: ['', [Validators.required, Validators.maxLength(60)]],
    rol: ['CAJERO' as Rol, Validators.required],
    contrasena: [''], // solo al crear
  });
  formClave = this.fb.group({
    contrasenaNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.usuariosService.listar().subscribe({
      next: u => this.usuarios.set(u),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  nuevo(): void {
    this.form.reset({ nombre: '', rol: 'CAJERO', contrasena: '' });
    this.form.controls.contrasena.setValidators([Validators.required, Validators.minLength(8), Validators.maxLength(72)]);
    this.form.controls.contrasena.updateValueAndValidity();
    this.errorModal.set('');
    this.editando.set('nuevo');
  }

  editar(u: Usuario): void {
    this.form.reset({ nombre: u.nombre, rol: u.rol, contrasena: '' });
    this.form.controls.contrasena.clearValidators();
    this.form.controls.contrasena.updateValueAndValidity();
    this.errorModal.set('');
    this.editando.set(u);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { nombre, rol, contrasena } = this.form.getRawValue();
    const actual = this.editando();
    const pedido = actual === 'nuevo' || actual === null
      ? this.usuariosService.crear(nombre, rol, contrasena)
      : this.usuariosService.actualizar(actual.id, nombre, rol);

    this.guardando.set(true);
    pedido.subscribe({
      next: () => { this.editando.set(null); this.guardando.set(false); this.cargar(); },
      error: err => { this.errorModal.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  abrirReseteo(u: Usuario): void {
    this.formClave.reset({ contrasenaNueva: '' });
    this.errorModal.set('');
    this.reseteando.set(u);
  }

  resetear(): void {
    const u = this.reseteando();
    if (!u || this.formClave.invalid) {
      this.formClave.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.usuariosService.resetearContrasena(u.id, this.formClave.getRawValue().contrasenaNueva).subscribe({
      next: () => {
        this.reseteando.set(null);
        this.guardando.set(false);
        this.aviso.set(`Se cambió la contraseña de ${u.nombre}`);
      },
      error: err => { this.errorModal.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }

  cambiarEstado(u: Usuario): void {
    this.usuariosService.cambiarEstado(u.id, !u.activo).subscribe({
      next: () => this.cargar(),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  /** Genera un código de un solo uso para que ese usuario recupere su contraseña. */
  generarCodigo(u: Usuario): void {
    this.error.set('');
    this.usuariosService.generarCodigoRecuperacion(u.id).subscribe({
      next: codigo => {
        this.copiado.set(false);
        this.codigoRecuperacion.set({ usuario: u, codigo });
      },
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  copiarCodigo(): void {
    const c = this.codigoRecuperacion();
    if (!c || !navigator.clipboard) return;
    navigator.clipboard.writeText(c.codigo.codigo).then(() => this.copiado.set(true)).catch(() => {});
  }

  invalido(campo: 'nombre' | 'rol' | 'contrasena'): boolean {
    const c = this.form.controls[campo];
    return c.touched && c.invalid;
  }
}
