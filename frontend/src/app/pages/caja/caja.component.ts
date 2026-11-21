import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Observable } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { Caja, MovimientoCaja, TipoMovimiento, nombreMetodo } from '../../core/models';
import { CajaService } from '../../core/services/caja.service';
import { mensajeDeError } from '../../core/errores';
import { ConfirmacionComponent } from '../../core/confirmacion.component';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

@Component({
  selector: 'app-caja',
  imports: [TablaTarjetasDirective, FormsModule, CurrencyPipe, DatePipe, ConfirmacionComponent],
  templateUrl: './caja.component.html',
})
export class CajaComponent implements OnInit {
  private cajaService = inject(CajaService);
  auth = inject(AuthService);
  readonly nombreMetodo = nombreMetodo;

  caja = signal<Caja | null | undefined>(undefined); // undefined = cargando
  cerrada = signal<Caja | null>(null);                // resultado del último cierre
  historial = signal<Caja[]>([]);
  paginaHistorial = signal(0);
  totalPaginasHistorial = signal(1);
  montoInicial = signal<number | null>(null);
  efectivoContado = signal<number | null>(null);
  observaciones = signal('');
  procesando = signal(false);
  error = signal('');
  /** Se está mostrando el cuadro "¿Cerrar la caja?". */
  confirmandoCierre = signal(false);

  // corrección del arqueo de una caja ya cerrada (desde el historial)
  corrigiendo = signal<Caja | null>(null);
  contadoCorregido = signal<number | null>(null);
  observacionesCorregidas = signal('');
  errorCorreccion = signal('');
  aviso = signal('');

  // movimientos de efectivo (pagos, retiros, cambio)
  tipoMovimiento = signal<TipoMovimiento>('EGRESO');
  montoMovimiento = signal<number | null>(null);
  motivoMovimiento = signal('');
  errorMovimiento = signal('');
  anulandoMovimiento = signal<MovimientoCaja | null>(null);

  /** Diferencia que quedaría con el contado que se está corrigiendo. */
  diferenciaCorregida = computed(() => {
    const c = this.corrigiendo();
    const contado = this.contadoCorregido();
    return c && contado != null ? contado - c.efectivoEsperado : null;
  });

  /** Diferencia que quedaría si se cierra con lo que se cargó como contado. */
  diferenciaPrevista = computed(() => {
    const c = this.caja();
    const contado = this.efectivoContado();
    return c && contado != null ? contado - c.efectivoEsperado : null;
  });

  ngOnInit(): void {
    this.cargar();
  }

  abrir(): void {
    const monto = this.montoInicial();
    if (monto == null || monto < 0) {
      this.error.set('Ingresá el monto inicial (0 o más)');
      return;
    }
    this.ejecutar(this.cajaService.abrir(monto), c => {
      this.caja.set(c);
      this.cerrada.set(null);
      this.montoInicial.set(null);
    });
  }

  cerrar(): void {
    const contado = this.efectivoContado();
    if (contado == null || contado < 0) {
      this.error.set('Ingresá cuánto efectivo hay en la caja');
      return;
    }
    this.error.set('');
    this.confirmandoCierre.set(true); // el cierre real se hace en confirmarCierre()
  }

  confirmarCierre(): void {
    const contado = this.efectivoContado();
    if (contado == null) return;
    this.ejecutar(this.cajaService.cerrar(contado, this.observaciones()), c => {
      this.confirmandoCierre.set(false);
      this.cerrada.set(c);
      this.caja.set(null);
      this.efectivoContado.set(null);
      this.observaciones.set('');
      this.cargarHistorial();
    });
  }

  abrirCorreccion(c: Caja): void {
    this.contadoCorregido.set(c.efectivoContado);
    this.observacionesCorregidas.set(c.observaciones ?? '');
    this.errorCorreccion.set('');
    this.corrigiendo.set(c);
  }

  guardarCorreccion(): void {
    const c = this.corrigiendo();
    const contado = this.contadoCorregido();
    if (!c) return;
    if (contado == null || contado < 0) {
      this.errorCorreccion.set('Ingresá el efectivo contado (0 o más)');
      return;
    }
    this.procesando.set(true);
    this.cajaService.corregirArqueo(c.id, contado, this.observacionesCorregidas()).subscribe({
      next: () => {
        this.corrigiendo.set(null);
        this.procesando.set(false);
        this.aviso.set(`Se actualizó el arqueo de la caja #${c.id}`);
        this.cerrada.set(null);
        this.cargarHistorial();
      },
      error: err => { this.errorCorreccion.set(mensajeDeError(err)); this.procesando.set(false); },
    });
  }

  registrarMovimiento(): void {
    const monto = this.montoMovimiento();
    const motivo = this.motivoMovimiento().trim();
    if (monto == null || monto <= 0 || !motivo) {
      this.errorMovimiento.set('Completá el monto (mayor a 0) y el motivo');
      return;
    }
    this.procesando.set(true);
    this.errorMovimiento.set('');
    this.cajaService.registrarMovimiento(this.tipoMovimiento(), monto, motivo).subscribe({
      next: () => {
        this.montoMovimiento.set(null);
        this.motivoMovimiento.set('');
        this.procesando.set(false);
        this.cargar();
      },
      error: err => { this.errorMovimiento.set(mensajeDeError(err)); this.procesando.set(false); },
    });
  }

  confirmarAnulacionMovimiento(): void {
    const m = this.anulandoMovimiento();
    if (!m) return;
    this.procesando.set(true);
    this.cajaService.anularMovimiento(m.id).subscribe({
      next: () => { this.anulandoMovimiento.set(null); this.procesando.set(false); this.errorMovimiento.set(''); this.cargar(); },
      error: err => { this.anulandoMovimiento.set(null); this.procesando.set(false); this.errorMovimiento.set(mensajeDeError(err)); },
    });
  }

  cargar(): void {
    this.cajaService.actual().subscribe({
      next: c => this.caja.set(c),
      error: err => this.error.set(mensajeDeError(err)),
    });
    this.cargarHistorial();
  }

  irAPaginaHistorial(pagina: number): void {
    this.paginaHistorial.set(pagina);
    this.cargarHistorial();
  }

  private cargarHistorial(): void {
    if (!this.auth.esAdmin()) return;
    this.cajaService.historial(this.paginaHistorial()).subscribe({
      next: h => { this.historial.set(h.contenido); this.totalPaginasHistorial.set(Math.max(1, h.totalPaginas)); },
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  private ejecutar(obs: Observable<Caja>, ok: (c: Caja) => void): void {
    this.procesando.set(true);
    this.error.set('');
    obs.subscribe({
      next: c => { ok(c); this.procesando.set(false); },
      error: err => { this.error.set(mensajeDeError(err)); this.procesando.set(false); this.confirmandoCierre.set(false); },
    });
  }
}
