import { Injectable, signal } from '@angular/core';

/**
 * Si el navegador tiene internet. Cuando el sistema está publicado en la nube, sin conexión no se puede
 * vender, así que la pantalla lo tiene que decir claro en vez de fallar en silencio.
 */
@Injectable({ providedIn: 'root' })
export class ConexionService {
  readonly enLinea = signal(typeof navigator === 'undefined' ? true : navigator.onLine);

  constructor() {
    window.addEventListener('online', () => this.enLinea.set(true));
    window.addEventListener('offline', () => this.enLinea.set(false));
  }
}
