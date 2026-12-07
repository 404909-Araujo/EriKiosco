// Guarda lo que el usuario venía cargando para no perderlo al cambiar de pantalla.
// Es solo del navegador: no viaja al servidor y no incluye contraseñas.

const PREFIJO = 'erikiosco.borrador.';
const VERSION = 3;

interface Guardado<T> {
  version: number;
  datos: T;
}

export function leerBorrador<T>(clave: string): T | null {
  try {
    const crudo = localStorage.getItem(PREFIJO + clave);
    if (!crudo) return null;
    const guardado = JSON.parse(crudo) as Guardado<T>;
    return guardado.version === VERSION ? guardado.datos : null;
  } catch {
    return null;
  }
}

export function guardarBorrador(clave: string, datos: unknown): void {
  try {
    localStorage.setItem(PREFIJO + clave, JSON.stringify({ version: VERSION, datos } satisfies Guardado<unknown>));
  } catch {
    // Si el navegador bloquea el almacenamiento o no queda espacio, se sigue sin borrador.
  }
}

export function borrarBorrador(clave: string): void {
  try {
    localStorage.removeItem(PREFIJO + clave);
  } catch {
    // idem
  }
}
