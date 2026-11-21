import { Component, inject } from '@angular/core';
import { TEMAS, TemaService } from '../../core/tema.service';

/** Selector de colores de la app. */
@Component({
  selector: 'app-elegir-tema',
  template: `
    <div class="card" style="max-width: 440px; width: 100%;">
      <div class="card-body">
        <h2 class="h5">Colores</h2>
        <p class="text-muted small">Se aplica al instante y queda guardado en este dispositivo.</p>
        <div class="temas" role="group" aria-label="Tema de colores">
          @for (t of temas; track t.valor) {
            <button type="button" class="tema" [class.tema--activo]="servicio.tema() === t.valor"
                    [attr.aria-pressed]="servicio.tema() === t.valor" (click)="servicio.elegir(t.valor)">
              <span class="tema__muestras" aria-hidden="true">
                @for (c of t.muestras; track c) { <span [style.background]="c"></span> }
              </span>
              @if (servicio.tema() === t.valor) { <i class="bi bi-check-circle-fill" aria-hidden="true"></i> }
              {{ t.nombre }}
            </button>
          }
        </div>
      </div>
    </div>
  `,
})
export class ElegirTemaComponent {
  servicio = inject(TemaService);
  readonly temas = TEMAS;
}
