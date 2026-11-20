import { Injectable, signal } from '@angular/core';
import { Venta } from './models';

/** Datos del encabezado y ancho del papel. Se guardan en esta PC (es la que tiene la impresora). */
export interface ConfiguracionTicket {
  nombreNegocio: string;
  /** Dirección, teléfono, CUIT… una línea por renglón. */
  encabezado: string;
  pie: string;
  anchoMm: 58 | 80;
  imprimirAlCobrar: boolean;
}

const CLAVE = 'erikiosco.ticket';

const POR_DEFECTO: ConfiguracionTicket = {
  nombreNegocio: 'EriKiosco',
  encabezado: '',
  pie: '¡Gracias por tu compra!',
  anchoMm: 80,
  imprimirAlCobrar: false,
};

export interface TicketAImprimir {
  venta: Venta;
  pagaCon: number | null;
  vuelto: number | null;
}

/**
 * Imprime el comprobante (no fiscal) de una venta. El ticket se dibuja en una zona oculta de la página
 * (ver app.component.html) y se llama a window.print() con estilos que muestran solo esa zona.
 */
@Injectable({ providedIn: 'root' })
export class TicketService {
  readonly configuracion = signal<ConfiguracionTicket>(leer());
  readonly aImprimir = signal<TicketAImprimir | null>(null);

  guardar(config: ConfiguracionTicket): void {
    this.configuracion.set(config);
    try {
      localStorage.setItem(CLAVE, JSON.stringify(config));
    } catch {
      // sin almacenamiento (modo privado): queda solo para esta sesión
    }
  }

  imprimir(venta: Venta, pagaCon: number | null = null, vuelto: number | null = null): void {
    this.aImprimir.set({ venta, pagaCon, vuelto });
    const estiloPagina = document.createElement('style');
    estiloPagina.textContent = `@page { size: ${this.configuracion().anchoMm}mm auto; margin: 0; }`;
    document.head.appendChild(estiloPagina);
    document.body.classList.add('imprimiendo-ticket');

    const terminar = () => {
      document.body.classList.remove('imprimiendo-ticket');
      estiloPagina.remove();
      this.aImprimir.set(null);
      window.removeEventListener('afterprint', terminar);
    };
    window.addEventListener('afterprint', terminar);
    // se espera un ciclo para que Angular dibuje el ticket antes de abrir el diálogo de impresión
    setTimeout(() => window.print(), 50);
  }
}

function leer(): ConfiguracionTicket {
  try {
    const guardada = localStorage.getItem(CLAVE);
    return guardada ? { ...POR_DEFECTO, ...JSON.parse(guardada) } : POR_DEFECTO;
  } catch {
    return POR_DEFECTO;
  }
}
