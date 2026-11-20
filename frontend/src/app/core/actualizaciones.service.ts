import { Injectable, NgZone, inject, signal } from '@angular/core';
import { SwUpdate } from '@angular/service-worker';
import { filter, interval } from 'rxjs';

/**
 * Avisa cuando se publicó una versión nueva de la app. Como en el kiosco la app queda abierta todo el día,
 * además de revisar al abrirla se revisa cada 30 minutos.
 */
@Injectable({ providedIn: 'root' })
export class ActualizacionesService {
  private sw = inject(SwUpdate);
  private zona = inject(NgZone);
  readonly hayVersionNueva = signal(false);

  constructor() {
    if (!this.sw.isEnabled) return; // en desarrollo no hay service worker
    this.sw.versionUpdates
      .pipe(filter(e => e.type === 'VERSION_READY'))
      .subscribe(() => this.hayVersionNueva.set(true));
    // fuera de la zona de Angular: un temporizador permanente no deja que la app quede "estable"
    this.zona.runOutsideAngular(() =>
      interval(30 * 60 * 1000).subscribe(() => this.sw.checkForUpdate().catch(() => undefined)));
  }

  actualizar(): void {
    document.location.reload();
  }
}
