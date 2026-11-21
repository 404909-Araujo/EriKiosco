import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { Caja, Producto, ProductoVendido, ReporteVentas } from '../../core/models';
import { CajaService } from '../../core/services/caja.service';
import { ProductosService } from '../../core/services/productos.service';
import { ProveedoresService } from '../../core/services/proveedores.service';
import { ReportesService } from '../../core/services/reportes.service';
import { mensajeDeError } from '../../core/errores';
import { hoy, sumarDias } from '../../core/fechas';

interface Paso {
  titulo: string;
  texto: string;
  ruta: string;
  boton: string;
  hecho: boolean;
}

/** Resumen del día para quien administra, y guía de primeros pasos mientras el sistema está vacío. */
@Component({
  selector: 'app-inicio',
  imports: [CurrencyPipe, DatePipe, DecimalPipe, RouterLink],
  templateUrl: './inicio.component.html',
})
export class InicioComponent implements OnInit {
  private reportes = inject(ReportesService);
  private cajaService = inject(CajaService);
  private productosService = inject(ProductosService);
  private proveedoresService = inject(ProveedoresService);
  auth = inject(AuthService);

  readonly fechaHoy = new Date();
  cargando = signal(true);
  error = signal('');
  hoyR = signal<ReporteVentas | null>(null);
  ayerR = signal<ReporteVentas | null>(null);
  semana = signal<ReporteVentas | null>(null);
  masVendidos = signal<ProductoVendido[]>([]);
  stockBajo = signal<Producto[]>([]);
  caja = signal<Caja | null>(null);
  hayProveedores = signal(false);
  hayProductos = signal(false);
  hayCajas = signal(false);
  hayVentas = signal(false);

  saludo = computed(() => {
    const h = this.fechaHoy.getHours();
    return h < 13 ? 'Buen día' : h < 20 ? 'Buenas tardes' : 'Buenas noches';
  });

  pasos = computed<Paso[]>(() => [
    { titulo: 'Cargá un proveedor', texto: 'Quien te trae la mercadería.', ruta: '/proveedores', boton: 'Ir a proveedores', hecho: this.hayProveedores() },
    { titulo: 'Cargá tus productos', texto: 'Uno por uno o desde una planilla de Excel.', ruta: '/productos', boton: 'Ir a productos', hecho: this.hayProductos() },
    { titulo: 'Abrí la caja', texto: 'Con la plata que tenés para dar cambio.', ruta: '/caja', boton: 'Ir a caja', hecho: this.hayCajas() },
    { titulo: 'Hacé tu primera venta', texto: 'Tocá los productos y cobrá.', ruta: '/venta', boton: 'Ir a vender', hecho: this.hayVentas() },
  ]);
  pasosHechos = computed(() => this.pasos().filter(p => p.hecho).length);
  siguientePaso = computed(() => this.pasos().find(p => !p.hecho) ?? null);

  /** Los últimos 7 días, con cero en los que no hubo ventas. */
  dias = computed(() => {
    const porFecha = new Map((this.semana()?.porDia ?? []).map(d => [d.fecha, d.total]));
    const fin = hoy();
    return Array.from({ length: 7 }, (_, i) => {
      const fecha = sumarDias(fin, i - 6);
      return { fecha, total: porFecha.get(fecha) ?? 0, esHoy: fecha === fin };
    });
  });
  maxDia = computed(() => Math.max(1, ...this.dias().map(d => d.total)));

  ngOnInit(): void {
    const fin = hoy();
    const ayer = sumarDias(fin, -1);
    forkJoin({
      hoyR: this.reportes.ventas(fin, fin),
      ayerR: this.reportes.ventas(ayer, ayer),
      semana: this.reportes.ventas(sumarDias(fin, -6), fin),
      anio: this.reportes.ventas(sumarDias(fin, -365), fin),
      masVendidos: this.reportes.masVendidos(fin, fin, 5),
      stockBajo: this.productosService.stockBajo(),
      productos: this.productosService.listar('', true),
      proveedores: this.proveedoresService.listar(),
      caja: this.cajaService.actual(),
      cajas: this.cajaService.historial(0, 1),
    }).subscribe({
      next: r => {
        this.hoyR.set(r.hoyR);
        this.ayerR.set(r.ayerR);
        this.semana.set(r.semana);
        this.masVendidos.set(r.masVendidos);
        this.stockBajo.set(r.stockBajo);
        this.caja.set(r.caja);
        this.hayProductos.set(r.productos.length > 0);
        this.hayProveedores.set(r.proveedores.length > 0);
        this.hayCajas.set(r.cajas.totalElementos > 0);
        this.hayVentas.set(r.anio.cantidadVentas > 0);
        this.cargando.set(false);
      },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }
}
