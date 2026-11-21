import { AfterViewInit, Directive, ElementRef, OnDestroy, inject } from '@angular/core';

/**
 * En el celular muestra cada fila de la tabla como una tarjeta (ver .tabla-tarjetas en styles.css),
 * usando los títulos del encabezado como etiqueta de cada dato. Se actualiza sola cuando cambian las filas.
 */
@Directive({
  selector: 'table[appTablaTarjetas]',
  host: { class: 'tabla-tarjetas' },
})
export class TablaTarjetasDirective implements AfterViewInit, OnDestroy {
  private tabla = inject<ElementRef<HTMLTableElement>>(ElementRef).nativeElement;
  private observador?: MutationObserver;

  ngAfterViewInit(): void {
    this.etiquetar();
    this.observador = new MutationObserver(() => this.etiquetar());
    this.observador.observe(this.tabla, { childList: true, subtree: true });
  }

  ngOnDestroy(): void {
    this.observador?.disconnect();
  }

  private etiquetar(): void {
    const titulos = Array.from(this.tabla.tHead?.rows[0]?.cells ?? []).map(c => c.textContent?.trim() ?? '');
    for (const cuerpo of Array.from(this.tabla.tBodies)) {
      for (const fila of Array.from(cuerpo.rows)) {
        Array.from(fila.cells).forEach((celda, i) => {
          const etiqueta = celda.colSpan > 1 ? '' : titulos[i] ?? '';
          if (celda.getAttribute('data-etiqueta') !== etiqueta) celda.setAttribute('data-etiqueta', etiqueta);
        });
      }
    }
  }
}
