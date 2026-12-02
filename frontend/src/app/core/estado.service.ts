import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../environments/environment';

/** Versión y hora del servidor, para mostrar en "Mi cuenta" y poder pedir soporte. */
@Injectable({ providedIn: 'root' })
export class EstadoService {
  private http = inject(HttpClient);

  readonly version = signal('');
  readonly horaDelServidor = signal('');

  constructor() {
    this.http.get<{ version: string; horaDelServidor: string }>(`${environment.apiUrl}/estado/version`).subscribe({
      next: i => {
        this.version.set(i.version);
        this.horaDelServidor.set(i.horaDelServidor);
      },
      error: () => {
        // si falla, simplemente no se muestra
      },
    });
  }
}
