import { Component, input, output } from '@angular/core';

/**
 * Cuadro de confirmación centrado en la página (reemplaza al confirm() del navegador).
 * El contenido entre las etiquetas se muestra como detalle:
 *
 *   <app-confirmacion titulo="¿Cerrar la caja?" textoConfirmar="Cerrar caja" [peligro]="true"
 *                     (confirmar)="..." (cancelar)="...">
 *     Después no se pueden registrar más ventas en ella.
 *   </app-confirmacion>
 */
@Component({
  selector: 'app-confirmacion',
  template: `
    <div class="modal-fondo" (click)="cancelar.emit()" (keydown.escape)="cancelar.emit()">
      <div class="modal-caja card" style="max-width: 440px; margin-top: 12vh;" role="dialog" aria-modal="true"
           (click)="$event.stopPropagation()">
        <div class="card-body">
          <h2 class="h5">
            <i class="bi me-1" [class.bi-exclamation-triangle-fill]="peligro()" [class.text-danger]="peligro()"
               [class.bi-question-circle-fill]="!peligro()" [class.text-primary]="!peligro()"></i>
            {{ titulo() }}
          </h2>
          <div class="text-muted mb-4"><ng-content /></div>
          <div class="d-flex justify-content-end gap-2">
            <button type="button" class="btn btn-outline-secondary" [disabled]="procesando()" (click)="cancelar.emit()">
              {{ textoCancelar() }}
            </button>
            <button type="button" class="btn" [class.btn-danger]="peligro()" [class.btn-primary]="!peligro()"
                    [disabled]="procesando()" (click)="confirmar.emit()">
              @if (procesando()) { <span class="spinner-border spinner-border-sm me-1"></span> }
              {{ textoConfirmar() }}
            </button>
          </div>
        </div>
      </div>
    </div>
  `,
})
export class ConfirmacionComponent {
  titulo = input.required<string>();
  textoConfirmar = input('Confirmar');
  textoCancelar = input('Cancelar');
  /** Acción destructiva o difícil de deshacer: botón rojo e ícono de advertencia. */
  peligro = input(false);
  /** Deshabilita los botones mientras se ejecuta la acción. */
  procesando = input(false);

  confirmar = output<void>();
  cancelar = output<void>();
}
