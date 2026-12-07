import { Component, computed, input } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ConfiguracionTicket, TicketAImprimir } from './ticket.service';
import { Detalle, nombreMetodo, textoCantidad } from './models';

/** Comprobante de una venta para impresora térmica (58 u 80 mm). No es una factura. */
@Component({
  selector: 'app-ticket',
  imports: [CurrencyPipe, DatePipe],
  template: `
    @let t = ticket();
    @let c = config();
    <div class="ticket" [style.width.mm]="c.anchoMm - 6" [class.ticket-angosto]="c.anchoMm === 58">
      <div class="text-center">
        <div class="ticket-nombre">{{ c.nombreNegocio }}</div>
        @for (linea of lineasEncabezado(); track $index) { <div>{{ linea }}</div> }
      </div>
      <div class="ticket-linea"></div>
      <div class="d-flex justify-content-between">
        <span>Venta #{{ t.venta.id }}</span>
        <span>{{ t.venta.fecha | date:'dd/MM/yy HH:mm' }}</span>
      </div>
      <div>Atendió: {{ t.venta.usuarioNombre }}</div>
      <div class="ticket-linea"></div>

      @for (d of t.venta.items; track $index) {
        <div>{{ d.productoNombre }}@if (d.promocionNombre) { <span> ({{ d.promocionNombre }})</span> }</div>
        <div class="d-flex justify-content-between ps-2">
          <span>{{ cantidad(d) }} x {{ d.precioUnitario | currency }}</span>
          <span>{{ d.subtotal | currency }}</span>
        </div>
      }

      <div class="ticket-linea"></div>
      <div class="d-flex justify-content-between ticket-total">
        <span>TOTAL</span><span>{{ t.venta.total | currency }}</span>
      </div>
      <div class="d-flex justify-content-between">
        <span>Pago</span><span>{{ metodo() }}</span>
      </div>
      @if (t.pagaCon !== null) {
        <div class="d-flex justify-content-between"><span>Paga con</span><span>{{ t.pagaCon | currency }}</span></div>
      }
      @if (t.vuelto !== null && t.vuelto > 0) {
        <div class="d-flex justify-content-between"><span>Vuelto</span><span>{{ t.vuelto | currency }}</span></div>
      }
      <div class="ticket-linea"></div>
      @if (c.pie) { <div class="text-center">{{ c.pie }}</div> }
      <div class="text-center ticket-legal">Comprobante no válido como factura</div>
    </div>
  `,
  styles: `
    .ticket { font-family: 'Courier New', monospace; font-size: 12px; line-height: 1.3; color: #000; background: #fff; padding: 2mm 0; }
    .ticket-angosto { font-size: 10.5px; }
    .ticket-nombre { font-size: 1.35em; font-weight: bold; }
    .ticket-total { font-size: 1.25em; font-weight: bold; }
    .ticket-linea { border-top: 1px dashed #000; margin: 1.5mm 0; }
    .ticket-legal { font-size: .85em; margin-top: 1mm; }
  `,
})
export class TicketComponent {
  ticket = input.required<TicketAImprimir>();
  config = input.required<ConfiguracionTicket>();

  lineasEncabezado = computed(() => this.config().encabezado.split('\n').map(l => l.trim()).filter(Boolean));
  metodo = computed(() => nombreMetodo(this.ticket().venta.metodoPago));

  cantidad(d: Detalle): string {
    return textoCantidad(d);
  }
}
