import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { mensajeDeError } from '../../core/errores';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);

  form = inject(FormBuilder).nonNullable.group({
    nombre: ['', Validators.required],
    contrasena: ['', Validators.required],
  });
  cargando = signal(false);
  error = signal('');

  constructor() {
    if (this.auth.logueado()) this.router.navigate([this.auth.esAdmin() ? '/inicio' : '/venta']);
  }

  ingresar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    const { nombre, contrasena } = this.form.getRawValue();
    this.auth.login(nombre, contrasena).subscribe({
      next: () => this.router.navigate([this.auth.esAdmin() ? '/inicio' : '/venta']),
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cargando.set(false);
      },
    });
  }
}
