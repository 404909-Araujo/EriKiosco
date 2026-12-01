import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { UsuariosService } from '../../core/services/usuarios.service';
import { mensajeDeError } from '../../core/errores';

type Modo = 'codigo' | 'admin';

/**
 * Recuperación de contraseña sin sesión:
 *  - "codigo": código de un solo uso que genera un ADMIN desde la pantalla Usuarios.
 *  - "admin": clave maestra del servidor, para cuando nadie puede entrar (solo cuentas ADMIN).
 */
@Component({
  selector: 'app-recuperar',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './recuperar.component.html',
})
export class RecuperarComponent {
  private usuarios = inject(UsuariosService);

  modo = signal<Modo>('codigo');
  cargando = signal(false);
  error = signal('');
  listo = signal('');

  private fb = inject(FormBuilder).nonNullable;
  formCodigo = this.fb.group({
    nombre: ['', Validators.required],
    codigo: ['', Validators.required],
    contrasenaNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    repetir: ['', Validators.required],
  });
  formAdmin = this.fb.group({
    nombre: ['', Validators.required],
    clave: ['', Validators.required],
    contrasenaNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    repetir: ['', Validators.required],
  });

  cambiarModo(modo: Modo): void {
    this.modo.set(modo);
    this.error.set('');
    this.listo.set('');
  }

  conCodigo(): void {
    if (this.formCodigo.invalid) {
      this.formCodigo.markAllAsTouched();
      return;
    }
    const { nombre, codigo, contrasenaNueva, repetir } = this.formCodigo.getRawValue();
    if (contrasenaNueva !== repetir) {
      this.error.set('Las contraseñas no coinciden');
      return;
    }
    this.enviar(() => this.usuarios.recuperarContrasena(nombre, codigo, contrasenaNueva));
  }

  conClaveMaestra(): void {
    if (this.formAdmin.invalid) {
      this.formAdmin.markAllAsTouched();
      return;
    }
    const { nombre, clave, contrasenaNueva, repetir } = this.formAdmin.getRawValue();
    if (contrasenaNueva !== repetir) {
      this.error.set('Las contraseñas no coinciden');
      return;
    }
    this.enviar(() => this.usuarios.recuperarAdmin(nombre, clave, contrasenaNueva));
  }

  private enviar(pedido: () => Observable<unknown>): void {
    this.cargando.set(true);
    this.error.set('');
    pedido().subscribe({
      next: () => {
        this.cargando.set(false);
        this.listo.set('Listo. Ya podés iniciar sesión con tu contraseña nueva.');
      },
      error: err => {
        this.cargando.set(false);
        this.error.set(mensajeDeError(err));
      },
    });
  }

  invalido(form: 'codigo' | 'admin', campo: string): boolean {
    const c = form === 'codigo' ? this.formCodigo.get(campo) : this.formAdmin.get(campo);
    return !!c && c.touched && c.invalid;
  }
}
