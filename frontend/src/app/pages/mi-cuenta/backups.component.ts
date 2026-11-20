import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { mensajeDeError } from '../../core/errores';

interface Backup {
  fecha: string;
  archivo: string;
  tamanoBytes: number;
  nombre: string;
}

/** Copias de seguridad de la base: se hace una sola todos los días y se puede pedir una en el momento (solo ADMIN). */
@Component({
  selector: 'app-backups',
  imports: [DatePipe, DecimalPipe],
  template: `
    <div class="card" style="max-width: 640px; width: 100%;">
      <div class="card-body">
        <h2 class="h5">Copias de seguridad</h2>
        @if (disponible() === false) {
          <p class="text-muted small mb-0"><i class="bi bi-cloud-check"></i> La base está en la nube: el proveedor hace las copias de seguridad automáticamente todos los días.</p>
        } @else {
        <p class="text-muted small">
          El sistema hace una copia completa de la base todos los días a las 23:30 (si está abierto).
          Los archivos quedan en la PC del SQL Server. Conviene copiar el último a un pendrive o a la nube cada tanto.
        </p>
        <button class="btn btn-outline-primary mb-3" [disabled]="haciendo()" (click)="hacer()">
          @if (haciendo()) { <span class="spinner-border spinner-border-sm me-1"></span> } @else { <i class="bi bi-database-down"></i> }
          Hacer una copia ahora
        </button>
        @if (aviso()) { <div class="alert alert-success py-2">{{ aviso() }}</div> }
        @if (error()) { <div class="alert alert-danger py-2">{{ error() }}</div> }

        @if (backups().length) {
          <div class="table-responsive">
            <table class="table table-sm align-middle mb-0">
              <thead><tr><th>Fecha</th><th>Archivo</th><th class="text-end">Tamaño</th></tr></thead>
              <tbody>
                @for (b of backups(); track b.archivo + b.fecha) {
                  <tr>
                    <td class="text-nowrap">{{ b.fecha | date:'dd/MM/yy HH:mm' }}</td>
                    <td><small class="font-monospace text-break">{{ b.archivo }}</small></td>
                    <td class="text-end text-nowrap">{{ b.tamanoBytes / 1048576 | number:'1.1-1' }} MB</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        } @else {
          <p class="text-muted small mb-0">Todavía no hay copias registradas.</p>
        }
        }
      </div>
    </div>
  `,
})
export class BackupsComponent implements OnInit {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/backups`;

  disponible = signal<boolean | null>(null);
  backups = signal<Backup[]>([]);
  haciendo = signal(false);
  aviso = signal('');
  error = signal('');

  ngOnInit(): void {
    this.http.get<boolean>(`${this.url}/disponible`).subscribe({
      next: d => { this.disponible.set(d); if (d) this.cargar(); },
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  cargar(): void {
    this.http.get<Backup[]>(this.url).subscribe({
      next: b => this.backups.set(b),
      error: err => this.error.set(mensajeDeError(err)),
    });
  }

  hacer(): void {
    this.haciendo.set(true);
    this.error.set('');
    this.aviso.set('');
    this.http.post<Backup>(this.url, null).subscribe({
      next: b => { this.haciendo.set(false); this.aviso.set(`Copia hecha: ${b.archivo}`); this.cargar(); },
      error: err => { this.haciendo.set(false); this.error.set(mensajeDeError(err)); },
    });
  }
}
