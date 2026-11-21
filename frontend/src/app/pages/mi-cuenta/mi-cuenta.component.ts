import { Component, inject, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { UsuariosService } from '../../core/services/usuarios.service';
import { mensajeDeError } from '../../core/errores';
import { FormsModule } from '@angular/forms';
import { ConfiguracionTicket, TicketAImprimir, TicketService } from '../../core/ticket.service';
import { TicketComponent } from '../../core/ticket.component';
import { BackupsComponent } from './backups.component';
import { ElegirTemaComponent } from './elegir-tema.component';

/** La nueva contraseña y su repetición tienen que coincidir. */
function coinciden(grupo: AbstractControl): ValidationErrors | null {
  const nueva = grupo.get('contrasenaNueva')?.value;
  const repetida = grupo.get('repetida')?.value;
  return nueva && repetida && nueva !== repetida ? { noCoinciden: true } : null;
}

@Component({
  selector: 'app-mi-cuenta',
  imports: [ReactiveFormsModule, FormsModule, TicketComponent, BackupsComponent, ElegirTemaComponent],
  templateUrl: './mi-cuenta.component.html',
})
export class MiCuentaComponent {
  private usuariosService = inject(UsuariosService);
  auth = inject(AuthService);

  form = inject(FormBuilder).nonNullable.group({
    contrasenaActual: ['', Validators.required],
    contrasenaNueva: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
    repetida: ['', Validators.required],
  }, { validators: coinciden });

  guardando = signal(false);
  error = signal('');
  ok = signal(false);

  // configuración del ticket (se guarda en esta PC)
  private tickets = inject(TicketService);
  ticket = signal<ConfiguracionTicket>({ ...this.tickets.configuracion() });
  ticketGuardado = signal(false);
  readonly ejemplo: TicketAImprimir = {
    venta: {
      id: 123, fecha: new Date().toISOString(), total: 2550, metodoPago: 'EFECTIVO', cajaId: 1, activo: true,
      usuarioId: 1, usuarioNombre: 'Cajero',
      items: [
        { productoId: 1, productoNombre: 'Alfajor triple', cantidad: 2, precioUnitario: 850, subtotal: 1700 },
        { productoId: 2, productoNombre: 'Agua 500 ml', cantidad: 1, precioUnitario: 850, subtotal: 850 },
      ],
    },
    pagaCon: 3000,
    vuelto: 450,
  };

  cambiarTicket<K extends keyof ConfiguracionTicket>(campo: K, valor: ConfiguracionTicket[K]): void {
    this.ticket.update(t => ({ ...t, [campo]: valor }));
    this.ticketGuardado.set(false);
  }

  guardarTicket(): void {
    this.tickets.guardar(this.ticket());
    this.ticketGuardado.set(true);
  }

  probarTicket(): void {
    this.tickets.guardar(this.ticket());
    this.tickets.imprimir(this.ejemplo.venta, this.ejemplo.pagaCon, this.ejemplo.vuelto);
  }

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
