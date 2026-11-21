import { Injectable, signal } from '@angular/core';

export type Tema = 'calida' | 'azul';

export const TEMAS: { valor: Tema; nombre: string; barra: string; muestras: string[] }[] = [
  { valor: 'calida', nombre: 'Cálida', barra: '#efe2d3', muestras: ['#a66a50', '#f1e6d6', '#e8cda2', '#efe2d3', '#ffffff', '#4a403a'] },
  { valor: 'azul', nombre: 'Azul', barra: '#164e63', muestras: ['#164e63', '#0891b2', '#14b8a6', '#cffafe', '#f0f9ff', '#1e293b'] },
];

const CLAVE = 'erikiosco.tema';

/** Tema de colores de la app. Se recuerda en este dispositivo. */
@Injectable({ providedIn: 'root' })
export class TemaService {
  readonly tema = signal<Tema>(leer());

  constructor() {
    this.aplicar(this.tema());
  }

  elegir(tema: Tema): void {
    this.tema.set(tema);
    this.aplicar(tema);
    try {
      localStorage.setItem(CLAVE, tema);
    } catch {
      // sin almacenamiento: dura hasta recargar
    }
  }

  private aplicar(tema: Tema): void {
    document.documentElement.dataset['tema'] = tema;
    const barra = TEMAS.find(t => t.valor === tema)?.barra;
    if (barra) document.querySelector('meta[name="theme-color"]')?.setAttribute('content', barra);
  }
}

function leer(): Tema {
  try {
    return localStorage.getItem(CLAVE) === 'azul' ? 'azul' : 'calida';
  } catch {
    return 'calida';
  }
}
