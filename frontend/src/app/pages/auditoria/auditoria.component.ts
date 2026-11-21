import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { mensajeDeError } from '../../core/errores';
import { hoy } from '../../core/fechas';
import { TablaTarjetasDirective } from '../../core/tabla-tarjetas.directive';

interface RegistroAuditoria {
  id: number;
  fecha: string;
  usuarioNombre: string;
  accion: string;
  entidad: string;
  idEntidad: number | null;
  detalle: string;
}

const ACCIONES: Record<string, { nombre: string; color: string }> = {
  ANULAR_VENTA: { nombre: 'Anuló una venta', color: 'danger' },
  ANULAR_COMPRA: { nombre: 'Anuló una compra', color: 'danger' },
  ANULAR_MOVIMIENTO: { nombre: 'Anuló un movimiento de caja', color: 'danger' },
  CORREGIR_ARQUEO: { nombre: 'Corrigió un arqueo', color: 'warning' },
  CAMBIAR_PRECIO: { nombre: 'Cambió un precio', color: 'primary' },
  ACTUALIZAR_PRECIOS: { nombre: 'Actualizó precios en bloque', color: 'primary' },
  IMPORTAR_PRODUCTOS: { nombre: 'Importó productos', color: 'primary' },
  CREAR_USUARIO: { nombre: 'Creó un usuario', color: 'secondary' },
  MODIFICAR_USUARIO: { nombre: 'Modificó un usuario', color: 'secondary' },
  ACTIVAR_USUARIO: { nombre: 'Activó un usuario', color: 'secondary' },
  DESACTIVAR_USUARIO: { nombre: 'Desactivó un usuario', color: 'secondary' },
  RESETEAR_CONTRASENA: { nombre: 'Cambió una contraseña', color: 'secondary' },
};

/** Quién anuló, corrigió o cambió qué, y cuándo (solo ADMIN). */
@Component({
  selector: 'app-auditoria',
  imports: [TablaTarjetasDirective, FormsModule, DatePipe],
  template: `
    <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
      <h1 class="h3 mb-0"><i class="bi bi-journal-text"></i> Auditoría</h1>
      <div class="d-flex flex-wrap align-items-center gap-2">
        <label class="text-muted small" for="desdeAud">Desde</label>
        <input id="desdeAud" type="date" class="form-control" style="width: auto;" [ngModel]="desde()" (ngModelChange)="desde.set($event)">
        <label class="text-muted small" for="hastaAud">Hasta</label>
        <input id="hastaAud" type="date" class="form-control" style="width: auto;" [ngModel]="hasta()" (ngModelChange)="hasta.set($event)">
        <select class="form-select" style="width: auto;" aria-label="Tipo de acción" [ngModel]="filtro()" (ngModelChange)="filtro.set($event)">
          <option value="">Todas las acciones</option>
          @for (a of acciones; track a[0]) { <option [value]="a[0]">{{ a[1].nombre }}</option> }
        </select>
        <button class="btn btn-primary" (click)="cargar()"><i class="bi bi-search"></i> Ver</button>
      </div>
    </div>

    @if (error()) { <div class="alert alert-danger">{{ error() }}</div> }

    <div class="card">
      <div class="card-body">
        <p class="text-muted small">Anulaciones, correcciones de arqueo, cambios de precio y de usuarios. Se muestran hasta 500 registros.</p>
        <div class="table-responsive">
          <table appTablaTarjetas class="table table-sm table-hover align-middle mb-0">
            <thead><tr><th>Fecha</th><th>Usuario</th><th>Acción</th><th>Detalle</th></tr></thead>
            <tbody>
              @for (r of visibles(); track r.id) {
                <tr>
                  <td class="text-nowrap">{{ r.fecha | date:'dd/MM/yy HH:mm' }}</td>
                  <td>{{ r.usuarioNombre }}</td>
                  <td class="text-nowrap">
                    <span class="badge text-bg-{{ info(r.accion).color }}">{{ info(r.accion).nombre }}</span>
                    @if (r.idEntidad) { <small class="text-muted ms-1">#{{ r.idEntidad }}</small> }
                  </td>
                  <td><small>{{ r.detalle }}</small></td>
                </tr>
              } @empty {
                <tr><td colspan="4" class="text-center text-muted py-4">
                  @if (cargando()) { <span class="spinner-border spinner-border-sm"></span> } @else { No hay registros en ese período }
                </td></tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `,
})
export class AuditoriaComponent implements OnInit {
  private http = inject(HttpClient);
  readonly acciones = Object.entries(ACCIONES);

  desde = signal(haceDias(30));
  hasta = signal(hoy());
  filtro = signal('');
  registros = signal<RegistroAuditoria[]>([]);
  cargando = signal(false);
  error = signal('');

  visibles = computed(() => this.filtro() ? this.registros().filter(r => r.accion === this.filtro()) : this.registros());

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set('');
    const params = new HttpParams().set('desde', this.desde()).set('hasta', this.hasta());
    this.http.get<RegistroAuditoria[]>(`${environment.apiUrl}/auditoria`, { params }).subscribe({
      next: r => { this.registros.set(r); this.cargando.set(false); },
      error: err => { this.error.set(mensajeDeError(err)); this.cargando.set(false); },
    });
  }

  info(accion: string): { nombre: string; color: string } {
    return ACCIONES[accion] ?? { nombre: accion, color: 'secondary' };
  }
}

function haceDias(dias: number): string {
  const d = new Date();
  d.setDate(d.getDate() - dias);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}
