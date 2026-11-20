/**
 * Lectura de archivos CSV como los que guarda Excel: separador ";" (configuración argentina) o ",",
 * campos entre comillas, y codificación UTF-8 o Windows-1252 (la de "CSV (delimitado por comas)").
 */

/** Lee el archivo probando UTF-8 y, si aparecen caracteres inválidos, Windows-1252. */
export async function leerTexto(archivo: File): Promise<string> {
  const bytes = await archivo.arrayBuffer();
  const utf8 = new TextDecoder('utf-8').decode(bytes);
  const texto = utf8.includes('�') ? new TextDecoder('windows-1252').decode(bytes) : utf8;
  return texto.replace(/^﻿/, '');
}

/** Devuelve las filas como listas de celdas (incluye la de encabezado). Ignora filas vacías. */
export function parsearCsv(texto: string): string[][] {
  const primeraLinea = texto.split(/\r?\n/, 1)[0] ?? '';
  const separador = contar(primeraLinea, ';') >= contar(primeraLinea, ',') ? ';' : ',';

  const filas: string[][] = [];
  let fila: string[] = [];
  let celda = '';
  let entreComillas = false;
  for (let i = 0; i < texto.length; i++) {
    const c = texto[i];
    if (entreComillas) {
      if (c === '"' && texto[i + 1] === '"') { celda += '"'; i++; }
      else if (c === '"') entreComillas = false;
      else celda += c;
    } else if (c === '"') {
      entreComillas = true;
    } else if (c === separador) {
      fila.push(celda); celda = '';
    } else if (c === '\n' || c === '\r') {
      if (c === '\r' && texto[i + 1] === '\n') i++;
      fila.push(celda); celda = '';
      if (fila.some(x => x.trim())) filas.push(fila);
      fila = [];
    } else {
      celda += c;
    }
  }
  fila.push(celda);
  if (fila.some(x => x.trim())) filas.push(fila);
  return filas;
}

/** Arma un CSV con ";" (lo abre bien el Excel en español). */
export function generarCsv(filas: string[][]): string {
  const escapar = (v: string) => /[";\n]/.test(v) ? `"${v.replace(/"/g, '""')}"` : v;
  return '﻿' + filas.map(f => f.map(escapar).join(';')).join('\r\n');
}

/** Normaliza un encabezado: minúsculas, sin acentos ni espacios ni guiones. */
export function normalizarEncabezado(s: string): string {
  return s.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().replace(/[^a-z]/g, '');
}

function contar(s: string, c: string): number {
  return s.split(c).length - 1;
}
