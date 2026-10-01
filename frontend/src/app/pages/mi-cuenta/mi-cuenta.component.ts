import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { UsuariosService } from '../../core/services/usuarios.service';
import { mensajeDeError } from '../../core/errores';

/** La nueva contraseña y su repetición tienen que coincidir. */
function coinciden(grupo: AbstractControl): ValidationErrors | null {
  const nueva = grupo.get('contrasenaNueva')?.value;
  const repetida = grupo.get('repetida')?.value;
  return nueva && repetida && nueva !== repetida ? { noCoinciden: true } : null;
}

@Component({
  selector: 'app-mi-cuenta',
  imports: [ReactiveFormsModule],
  templateUrl: './mi-cuenta.component.html',
})
export class MiCuentaComponent {
  private usuariosService = inject(UsuariosService);
  auth = inject(AuthService);

  form = inject(FormBuilder).nonNullable.group({
    contrasenaActual: ['', Validators.required],
    contrasenaNueva: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(72)]],
    repetida: ['', Validators.required],
  }, { validators: coinciden });

  guardando = signal(false);
  error = signal('');
  ok = signal(false);

  cambiar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { contrasenaActual, contrasenaNueva } = this.form.getRawValue();
    this.guardando.set(true);
    this.error.set('');
    this.ok.set(false);
    this.usuariosService.cambiarMiContrasena(contrasenaActual, contrasenaNueva).subscribe({
      next: () => { this.ok.set(true); this.form.reset(); this.guardando.set(false); },
      error: err => { this.error.set(mensajeDeError(err)); this.guardando.set(false); },
    });
  }
}
