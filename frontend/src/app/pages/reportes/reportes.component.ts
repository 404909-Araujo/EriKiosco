import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe, PercentPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ProductoVendido, ReporteVentas, nombreMetodo } from '../../core/models';
import { ReportesService } from '../../core/services/reportes.service';
import { mensajeDeError } from '../../core/errores';
import { hoy, primerDiaDelMes } from '../../core/fechas';

@Component({
  selector: 'app-reportes',
  imports: [FormsModule, CurrencyPipe, DatePipe, DecimalPipe, PercentPipe],
  templateUrl: './reportes.component.html',
})
export class ReportesComponent implements OnInit {
  private reportesService = inject(ReportesService);
  readonly nombreMetodo = nombreMetodo;

  desde = signal(primerDiaDelMes());
  hasta = signal(hoy());
  reporte = signal<ReporteVentas | null>(null);
  masVendidos = signal<ProductoVendido[]>([]);
  cargando = signal(false);
  error = signal('');

  /** Máximos para escalar las barras al 100%. */
  maxMetodo = computed(() => Math.max(1, ...(this.reporte()?.porMetodoPago.map(m => m.total) ?? [])));
  maxDia = computed(() => Math.max(1, ...(this.reporte()?.porDia.map(d => d.total) ?? [])));
  maxProducto = computed(() => Math.max(1, ...this.masVendidos().map(p => p.cantidad)));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    forkJoin({
      reporte: this.reportesService.ventas(this.desde(), this.hasta()),
      masVendidos: this.reportesService.masVendidos(this.desde(), this.hasta(), 10),
    }).subscribe({
      next: r => {
        this.reporte.set(r.reporte);
        this.masVendidos.set(r.masVendidos);
        this.cargando.set(false);
      },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  porcentaje(valor: number, maximo: number): number {
    return Math.round((valor / maximo) * 100);
  }
}
