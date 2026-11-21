/** Fecha local en formato AAAA-MM-DD (el que esperan los inputs type="date" y la API). */
export function aIso(fecha: Date): string {
  const mm = String(fecha.getMonth() + 1).padStart(2, '0');
  const dd = String(fecha.getDate()).padStart(2, '0');
  return `${fecha.getFullYear()}-${mm}-${dd}`;
}

export function hoy(): string {
  return aIso(new Date());
}

/** La fecha (AAAA-MM-DD) corrida una cantidad de días. */
export function sumarDias(iso: string, dias: number): string {
  const [a, m, d] = iso.split('-').map(Number);
  return aIso(new Date(a, m - 1, d + dias));
}

/** Días entre dos fechas, contando las dos puntas. */
export function diasEntre(desde: string, hasta: string): number {
  const [a1, m1, d1] = desde.split('-').map(Number);
  const [a2, m2, d2] = hasta.split('-').map(Number);
  return Math.round((Date.UTC(a2, m2 - 1, d2) - Date.UTC(a1, m1 - 1, d1)) / 86400000) + 1;
}

/** Cuánto cambió un valor respecto del anterior (0.25 = 25 %); null si no hay con qué comparar. */
export function variacion(actual: number, anterior: number): number | null {
  return anterior > 0 ? (actual - anterior) / anterior : null;
}

export function primerDiaDelMes(): string {
  const d = new Date();
  return aIso(new Date(d.getFullYear(), d.getMonth(), 1));
}
