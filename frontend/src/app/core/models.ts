// Tipos que espejan los DTOs del backend.

export type Rol = 'ADMIN' | 'CAJERO';
export type MetodoPago = 'EFECTIVO' | 'DEBITO' | 'CREDITO' | 'TRANSFERENCIA' | 'QR';

export const METODOS_PAGO: { valor: MetodoPago; nombre: string; icono: string }[] = [
  { valor: 'EFECTIVO', nombre: 'Efectivo', icono: 'bi-cash-coin' },
  { valor: 'DEBITO', nombre: 'Débito', icono: 'bi-credit-card' },
  { valor: 'CREDITO', nombre: 'Crédito', icono: 'bi-credit-card-2-front' },
  { valor: 'TRANSFERENCIA', nombre: 'Transferencia', icono: 'bi-bank' },
  { valor: 'QR', nombre: 'QR', icono: 'bi-qr-code' },
];

export function nombreMetodo(m: MetodoPago): string {
  return METODOS_PAGO.find(x => x.valor === m)?.nombre ?? m;
}

/** Cómo se pagó una compra a un proveedor. Solo el efectivo de la caja mueve la caja. */
export type FormaPagoCompra = 'EFECTIVO_CAJA' | 'TRANSFERENCIA' | 'OTRO';

export const FORMAS_PAGO_COMPRA: { valor: FormaPagoCompra; nombre: string; icono: string }[] = [
  { valor: 'EFECTIVO_CAJA', nombre: 'Efectivo de la caja', icono: 'bi-safe' },
  { valor: 'TRANSFERENCIA', nombre: 'Transferencia', icono: 'bi-bank' },
  { valor: 'OTRO', nombre: 'Otro / a cuenta', icono: 'bi-wallet2' },
];

export function nombreFormaPagoCompra(f: FormaPagoCompra): string {
  return FORMAS_PAGO_COMPRA.find(x => x.valor === f)?.nombre ?? f;
}

/** "2 cajas de 12 u." o "3 u." para mostrar un renglón de venta o compra. */
export function textoCantidad(d: { cantidad: number; unidadesPorCaja?: number | null }): string {
  if (d.unidadesPorCaja) {
    return `${d.cantidad} ${d.cantidad === 1 ? 'caja' : 'cajas'} de ${d.unidadesPorCaja} u.`;
  }
  return `${d.cantidad} u.`;
}

export interface LoginResponse {
  token: string;
  tipo: string;
  expiraEn: string;
  id: number;
  nombre: string;
  rol: Rol;
}

export interface Usuario {
  id: number;
  nombre: string;
  rol: Rol;
  activo: boolean;
}

/** Código de un solo uso para recuperar la contraseña. Se muestra una sola vez. */
export interface CodigoRecuperacion {
  nombre: string;
  codigo: string;
  expiraEn: string;
  /** QUÉ PASÓ CON EL AVISO POR WHATSAPP: no configurado, enviado o falló. */
  envioWhatsapp: 'NO_CONFIGURADO' | 'ENVIADO' | 'FALLO';
}

export interface Proveedor {
  id: number;
  nombre: string;
  telefono: string;
  email: string | null;
  direccion: string | null;
  activo: boolean;
}

export interface Producto {
  id: number;
  nombre: string;
  categoria: string;
  codigoBarras: string | null;
  precio: number;
  /** lo que cuesta reponerlo (último precio de compra); null = sin cargar */
  costo: number | null;
  /** cuántas unidades trae la caja; null = no se vende por caja */
  unidadesPorCaja: number | null;
  /** precio de la caja completa; null si no se vende por caja */
  precioCaja: number | null;
  /** código de barras propio de la caja; null si no tiene */
  codigoBarrasCaja: string | null;
  stockActual: number;
  stockMinimo: number;
  activo: boolean;
  idProveedor: number;
}

/** "3 cajas + 2 u." para mostrar el stock; vacío si el producto no se vende por caja. */
export function stockEnCajas(stock: number, unidadesPorCaja: number | null | undefined): string {
  if (!unidadesPorCaja || unidadesPorCaja < 2) return '';
  const cajas = Math.floor(stock / unidadesPorCaja);
  const sueltas = Math.round((stock - cajas * unidadesPorCaja) * 100) / 100;
  return `${cajas} ${cajas === 1 ? 'caja' : 'cajas'} + ${sueltas} u.`;
}

export type Redondeo = 'NINGUNO' | 'PESO' | 'DIEZ' | 'CINCUENTA' | 'CIEN';

export const REDONDEOS: { valor: Redondeo; nombre: string }[] = [
  { valor: 'NINGUNO', nombre: 'Sin redondear (centavos)' },
  { valor: 'PESO', nombre: 'Al peso, hacia arriba' },
  { valor: 'DIEZ', nombre: 'A $10, hacia arriba' },
  { valor: 'CINCUENTA', nombre: 'A $50, hacia arriba' },
  { valor: 'CIEN', nombre: 'A $100, hacia arriba' },
];

/** Renglón de la vista previa (o del resultado) de un aumento de precios. */
export interface PrecioNuevo {
  productoId: number;
  nombre: string;
  categoria: string;
  proveedorNombre: string;
  precioActual: number;
  precioNuevo: number;
}

/** Resultado de analizar (o importar) una planilla de productos. */
export interface ResultadoImportacion {
  altas: number;
  actualizaciones: number;
  conErrores: number;
  aplicado: boolean;
  filas: { numero: number; accion: 'ALTA' | 'ACTUALIZACION' | 'ERROR'; productoId: number | null; nombre: string | null; errores: string[] }[];
}

export interface ProductoEnPromocion {
  productoId: number;
  productoNombre: string;
  cantidad: number;
  precioUnitario: number;
  stockActual: number;
  productoActivo: boolean;
}

/** Combo de productos a precio fijo. */
export interface Promocion {
  id: number;
  nombre: string;
  precio: number;
  fechaDesde: string | null;
  fechaHasta: string | null;
  activo: boolean;
  /** Si es true, deja de ofrecerse cuando no queda stock para armarla. */
  cortaAlAgotarStock: boolean;
  /** Activa y dentro de sus fechas hoy. */
  vigente: boolean;
  /** Lo que costarían sus productos comprados sueltos. */
  precioRegular: number;
  ahorro: number;
  /** Cuántas se pueden vender ahora según el stock. */
  disponibles: number;
  items: ProductoEnPromocion[];
}

export interface Detalle {
  productoId: number;
  productoNombre: string;
  cantidad: number;
  /** Si se vendió/compró por caja, cuántas unidades traía (null = por unidad). */
  unidadesPorCaja?: number | null;
  precioUnitario: number;
  subtotal: number;
  /** Solo en ventas: la promoción de la que formó parte el renglón (null si se vendió suelto). */
  promocionId?: number | null;
  promocionNombre?: string | null;
}

export interface Venta {
  id: number;
  fecha: string;
  total: number;
  metodoPago: MetodoPago;
  cajaId: number | null;
  activo: boolean;
  usuarioId: number;
  usuarioNombre: string;
  items: Detalle[];
}

export interface Compra {
  id: number;
  fecha: string;
  total: number;
  proveedorId: number;
  proveedorNombre: string;
  usuarioId: number;
  usuarioNombre: string;
  activo: boolean;
  /** cómo se pagó (solo EFECTIVO_CAJA descuenta la caja) */
  formaPago: FormaPagoCompra;
  items: Detalle[];
}

/** Por qué se descuenta stock sin una venta. */
export type MotivoAjusteStock = 'CONSUMO_PROPIO' | 'ROTURA' | 'VENCIMIENTO' | 'OTRO';

export const MOTIVOS_AJUSTE_STOCK: { valor: MotivoAjusteStock; nombre: string; icono: string }[] = [
  { valor: 'CONSUMO_PROPIO', nombre: 'Consumo propio', icono: 'bi-house-heart' },
  { valor: 'ROTURA', nombre: 'Rotura o merma', icono: 'bi-tools' },
  { valor: 'VENCIMIENTO', nombre: 'Vencimiento', icono: 'bi-calendar-x' },
  { valor: 'OTRO', nombre: 'Otro motivo', icono: 'bi-three-dots' },
];

export function nombreMotivoAjuste(m: MotivoAjusteStock): string {
  return MOTIVOS_AJUSTE_STOCK.find(x => x.valor === m)?.nombre ?? m;
}

/** Mercadería que salió del stock sin venderse. El valor es informativo, al costo. */
export interface AjusteStock {
  id: number;
  fecha: string;
  productoId: number;
  productoNombre: string;
  cantidad: number;
  motivo: MotivoAjusteStock;
  detalle: string | null;
  costoUnitario: number | null;
  valorTotal: number | null;
  usuarioNombre: string;
  activo: boolean;
}

export interface TotalPorMetodo {
  metodoPago: MetodoPago;
  cantidad: number;
  total: number;
}

export type TipoMovimiento = 'INGRESO' | 'EGRESO';

/** Efectivo que entra o sale de la caja sin ser una venta. */
export interface MovimientoCaja {
  id: number;
  cajaId: number;
  fecha: string;
  tipo: TipoMovimiento;
  monto: number;
  motivo: string;
  usuarioNombre: string;
  activo: boolean;
}

/** Una página de un listado largo (pagina empieza en 0). */
export interface Pagina<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface Caja {
  id: number;
  abierta: boolean;
  fechaApertura: string;
  usuarioApertura: string;
  montoInicial: number;
  fechaCierre: string | null;
  usuarioCierre: string | null;
  cantidadVentas: number;
  totalVentas: number;
  ventasPorMetodo: TotalPorMetodo[];
  movimientos: MovimientoCaja[];
  totalIngresos: number;
  totalEgresos: number;
  /** monto inicial + ventas en efectivo + ingresos - egresos */
  efectivoEsperado: number;
  efectivoContado: number | null;
  diferencia: number | null;
  observaciones: string | null;
}

export interface ReporteVentas {
  desde: string;
  hasta: string;
  cantidadVentas: number;
  total: number;
  ticketPromedio: number;
  costo: number;
  ganancia: number;
  /** ganancia / ventas con costo conocido (0.25 = 25 %); null si no hay */
  margen: number | null;
  /** lo vendido de productos sin costo cargado (no entra en la ganancia) */
  ventasSinCosto: number;
  porMetodoPago: TotalPorMetodo[];
  porDia: { fecha: string; cantidad: number; total: number }[];
}

export interface ProductoVendido {
  productoId: number;
  nombre: string;
  cantidad: number;
  total: number;
  /** null si el producto nunca tuvo costo cargado */
  ganancia: number | null;
}

/** Gastos de un período: compras a proveedores y otras salidas de plata de la caja. */
export interface ReporteGastos {
  desde: string;
  hasta: string;
  cantidadCompras: number;
  totalCompras: number;
  comprasConCaja: number;
  comprasSinCaja: number;
  porProveedor: { proveedorId: number; proveedorNombre: string; cantidad: number; total: number }[];
  /** Todo el efectivo que salió de las cajas: compras con caja + otros egresos. */
  totalEgresosCaja: number;
  /** Egresos cargados a mano, sin contar los pagos de compras. */
  otrosEgresosCaja: number;
  /** Compras del período + otros egresos de caja. */
  totalSalidas: number;
  /** Mercadería retirada sin venta (consumo propio, rotura, vencimiento), al costo. */
  cantidadAjustesStock: number;
  /** Valor informativo de esa mercadería. No salió plata de la caja. */
  valorAjustesStock: number;
}

/** Formato de error de la API. */
export interface ErrorApi {
  status: number;
  mensaje: string;
  errores?: Record<string, string>;
}
