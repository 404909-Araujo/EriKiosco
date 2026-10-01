import { HttpErrorResponse } from '@angular/common/http';
import { ErrorApi } from './models';

/** Convierte un error HTTP en un mensaje legible para mostrar en pantalla. */
export function mensajeDeError(err: unknown): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) {
      return 'No se pudo conectar con el servidor. ¿Está levantado el backend?';
    }
    const cuerpo = err.error as ErrorApi | null;
    if (cuerpo?.errores) {
      const detalle = Object.entries(cuerpo.errores).map(([campo, motivo]) => `${campo}: ${motivo}`).join(' · ');
      return `${cuerpo.mensaje}: ${detalle}`;
    }
    if (cuerpo?.mensaje) return cuerpo.mensaje;
  }
  return 'Ocurrió un error inesperado';
}
