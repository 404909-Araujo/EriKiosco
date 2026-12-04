import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { mensajeDeError } from '../../core/errores';

/** La contraseña y su repetición tienen que coincidir. */
function coinciden(grupo: AbstractControl): ValidationErrors | null {
  const nueva = grupo.get('contrasena')?.value;
  const repetida = grupo.get('repetida')?.value;
  return nueva && repetida && nueva !== repetida ? { noCoinciden: true } : null;
}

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
    recordarUsuario: [true],
  });

  /** Solo para el primer arranque: crear el ADMIN cuando la base está vacía. */
  formAdmin = inject(FormBuilder).nonNullable.group(
    {
      nombre: ['', [Validators.required, Validators.maxLength(60)]],
      contrasena: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
      repetida: ['', Validators.required],
    },
    { validators: coinciden },
  );

  /** Pedido de cuenta de cajero: queda pendiente hasta que un ADMIN la active. */
  formRegistro = inject(FormBuilder).nonNullable.group(
    {
      nombre: ['', [Validators.required, Validators.maxLength(60)]],
      contrasena: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
      repetida: ['', Validators.required],
    },
    { validators: coinciden },
  );

  cargando = signal(false);
  verificando = signal(true);
  requiereAdmin = signal(false);
  mostrarRegistro = signal(false);
  mensaje = signal('');
  error = signal('');

  constructor() {
    if (this.auth.logueado()) {
      this.router.navigate([this.auth.esAdmin() ? '/inicio' : '/venta']);
      return;
    }
    // El último usuario que entró en este equipo queda escrito; la contraseña no se guarda.
    const recordado = this.auth.usuarioRecordado();
    if (recordado) {
      this.form.controls.nombre.setValue(recordado);
    }
    // Si la consulta falla (por ejemplo, sin internet), se muestra el login normal.
    this.auth.requiereAdminInicial().subscribe({
      next: e => {
        this.requiereAdmin.set(e.requiereAdmin);
        this.verificando.set(false);
      },
      error: () => this.verificando.set(false),
    });
  }

  ingresar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    this.mensaje.set('');
    const { nombre, contrasena } = this.form.getRawValue();
    this.auth.login(nombre, contrasena).subscribe({
      next: () => {
        if (this.form.controls.recordarUsuario.value) {
          this.auth.recordarUsuario(nombre);
        } else {
          this.auth.olvidarUsuario();
        }
        this.router.navigate([this.auth.esAdmin() ? '/inicio' : '/venta']);
      },
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cargando.set(false);
      },
    });
  }

  crearAdmin(): void {
    if (this.formAdmin.invalid) {
      this.formAdmin.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    const { nombre, contrasena } = this.formAdmin.getRawValue();
    this.auth.crearAdminInicial(nombre, contrasena).subscribe({
      next: () => {
        // Deja el nombre listo para el próximo inicio de sesión.
        this.auth.recordarUsuario(nombre);
        this.router.navigate(['/inicio']);
      },
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cargando.set(false);
      },
    });
  }

  abrirRegistro(): void {
    this.formRegistro.reset();
    this.error.set('');
    this.mensaje.set('');
    this.mostrarRegistro.set(true);
  }

  volverAlLogin(): void {
    this.mostrarRegistro.set(false);
    this.error.set('');
  }

  solicitarCuenta(): void {
    if (this.formRegistro.invalid) {
      this.formRegistro.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.error.set('');
    const { nombre, contrasena } = this.formRegistro.getRawValue();
    this.auth.solicitarCuenta(nombre, contrasena).subscribe({
      next: r => {
        this.mostrarRegistro.set(false);
        this.form.controls.nombre.setValue(nombre.trim());
        this.form.controls.contrasena.setValue('');
        this.form.controls.recordarUsuario.setValue(true);
        this.mensaje.set(r.mensaje);
        this.cargando.set(false);
      },
      error: err => {
        this.error.set(mensajeDeError(err));
        this.cargando.set(false);
      },
    });
  }
}
