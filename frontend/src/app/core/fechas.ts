/** Fecha local en formato AAAA-MM-DD (el que esperan los inputs type="date" y la API). */
export function aIso(fecha: Date): string {
  const mm = String(fecha.getMonth() + 1).padStart(2, '0');
  const dd = String(fecha.getDate()).padStart(2, '0');
  return `${fecha.getFullYear()}-${mm}-${dd}`;
}

export function hoy(): string {
  return aIso(new Date());
}

export function primerDiaDelMes(): string {
  const d = new Date();
  return aIso(new Date(d.getFullYear(), d.getMonth(), 1));
}
