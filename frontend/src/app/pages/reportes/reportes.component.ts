import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe, PercentPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ProductoVendido, ReporteGastos, ReporteVentas, nombreMetodo } from '../../core/models';
import { ReportesService } from '../../core/services/reportes.service';
import { mensajeDeError } from '../../core/errores';
import { diasEntre, hoy, primerDiaDelMes, sumarDias, variacion } from '../../core/fechas';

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
  /** El período inmediatamente anterior, de la misma cantidad de días. */
  anterior = signal<ReporteVentas | null>(null);
  masVendidos = signal<ProductoVendido[]>([]);
  gastos = signal<ReporteGastos | null>(null);
  cargando = signal(false);
  error = signal('');

  cambioTotal = computed(() => variacion(this.reporte()?.total ?? 0, this.anterior()?.total ?? 0));
  cambioGanancia = computed(() => variacion(this.reporte()?.ganancia ?? 0, this.anterior()?.ganancia ?? 0));
  cambioCantidad = computed(() => variacion(this.reporte()?.cantidadVentas ?? 0, this.anterior()?.cantidadVentas ?? 0));
  cambioTicket = computed(() => variacion(this.reporte()?.ticketPromedio ?? 0, this.anterior()?.ticketPromedio ?? 0));

  /** Máximos para escalar las barras al 100%. */
  maxMetodo = computed(() => Math.max(1, ...(this.reporte()?.porMetodoPago.map(m => m.total) ?? [])));
  maxDia = computed(() => Math.max(1, ...(this.reporte()?.porDia.map(d => d.total) ?? [])));
  maxProducto = computed(() => Math.max(1, ...this.masVendidos().map(p => p.cantidad)));
  maxProveedor = computed(() => Math.max(1, ...(this.gastos()?.porProveedor.map(p => p.total) ?? [])));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    const dias = diasEntre(this.desde(), this.hasta());
    forkJoin({
      anterior: this.reportesService.ventas(sumarDias(this.desde(), -dias), sumarDias(this.desde(), -1)),
      reporte: this.reportesService.ventas(this.desde(), this.hasta()),
      masVendidos: this.reportesService.masVendidos(this.desde(), this.hasta(), 10),
      gastos: this.reportesService.gastos(this.desde(), this.hasta()),
    }).subscribe({
      next: r => {
        this.reporte.set(r.reporte);
        this.anterior.set(r.anterior);
        this.masVendidos.set(r.masVendidos);
        this.gastos.set(r.gastos);
        this.cargando.set(false);
      },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  porcentaje(valor: number, maximo: number): number {
    return Math.round((valor / maximo) * 100);
  }
}
