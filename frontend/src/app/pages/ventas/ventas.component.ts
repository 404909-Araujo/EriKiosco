import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { Venta, nombreMetodo } from '../../core/models';
import { VentasService } from '../../core/services/ventas.service';
import { mensajeDeError } from '../../core/errores';
import { hoy } from '../../core/fechas';

@Component({
  selector: 'app-ventas',
  imports: [FormsModule, CurrencyPipe, DatePipe, DecimalPipe],
  templateUrl: './ventas.component.html',
})
export class VentasComponent implements OnInit {
  private ventasService = inject(VentasService);
  auth = inject(AuthService);
  readonly nombreMetodo = nombreMetodo;

  fecha = signal(hoy());
  ventas = signal<Venta[]>([]);
  abierta = signal<number | null>(null); // venta con el detalle desplegado
  cargando = signal(false);
  error = signal('');
  aviso = signal('');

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

  anular(v: Venta): void {
    if (!confirm(`¿Anular la venta #${v.id} por ${v.total}? El stock de sus productos vuelve al inventario.`)) return;
    this.ventasService.anular(v.id).subscribe({
      next: () => { this.aviso.set(`Venta #${v.id} anulada`); this.cargar(); },
      error: err => this.error.set(mensajeDeError(err)),
    });
  }
}
