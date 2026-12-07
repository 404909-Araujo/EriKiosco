import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { Venta, nombreMetodo, textoCantidad } from '../../core/models';
import { VentasService } from '../../core/services/ventas.service';
import { mensajeDeError } from '../../core/errores';
import { ConfirmacionComponent } from '../../core/confirmacion.component';
import { hoy } from '../../core/fechas';
import { TicketService } from '../../core/ticket.service';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

@Component({
  selector: 'app-ventas',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, ConfirmacionComponent],
  templateUrl: './ventas.component.html',
})
export class VentasComponent implements OnInit {
  private ventasService = inject(VentasService);
  auth = inject(AuthService);
  tickets = inject(TicketService);
  readonly nombreMetodo = nombreMetodo;
  readonly textoCantidad = textoCantidad;

  fecha = signal(hoy());
  ventas = signal<Venta[]>([]);
  abierta = signal<number | null>(null); // venta con el detalle desplegado
  cargando = signal(false);
  error = signal('');
  aviso = signal('');
  /** Venta que se está por anular (mientras se muestra el cuadro de confirmación). */
  anulando = signal<Venta | null>(null);
  procesando = signal(false);

  total = computed(() => this.ventas().reduce((s, v) => s + v.total, 0));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    this.ventasService.listar(this.fecha()).subscribe({
      next: v => { this.ventas.set(v); this.cargando.set(false); },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  alternar(id: number): void {
    this.abierta.set(this.abierta() === id ? null : id);
  }

  /** Pide confirmación antes de anular (se muestra un cuadro en la página). */
  anular(v: Venta): void {
    this.error.set('');
    this.anulando.set(v);
  }

  confirmarAnulacion(): void {
    const v = this.anulando();
    if (!v) return;
    this.procesando.set(true);
    this.ventasService.anular(v.id).subscribe({
      next: () => { this.cerrarConfirmacion(); this.aviso.set(`Venta #${v.id} anulada`); this.cargar(); },
      error: err => { this.cerrarConfirmacion(); this.error.set(mensajeDeError(err)); },
    });
  }

  cerrarConfirmacion(): void {
    this.anulando.set(null);
    this.procesando.set(false);
  }
}
