# Plan hacia la versión 1.0

Objetivo: que un kiosco pueda trabajar todo el día solo con EriKiosco.
Cada paso se cierra con tests (unitarios + integración), prueba en el navegador sobre `EriKiosco_copia`
y un commit propio. Las migraciones nuevas solo agregan columnas o tablas (no borran datos).

## Fase 1: uso diario (sin decisiones pendientes)

| # | Paso | Qué incluye | Estado |
|---|------|-------------|--------|
| 0 | Actualización masiva de precios | % por categoría/proveedor, redondeo, vista previa, protección contra doble envío | ✅ |
| 1 | Costo y margen | `Productos.costo`; la compra actualiza el costo; la venta guarda el costo del momento; ganancia en reportes y margen en productos | ✅ |
| 2 | Movimientos de caja | Egresos (pago a proveedor, retiro) e ingresos; entran en el efectivo esperado; una compra se puede marcar "pagada con la caja" | ✅ |
| 3 | Ticket imprimible | Comprobante no fiscal para impresora térmica (58/80 mm) o PDF, desde Vender y desde Ventas | ✅ |
| 4 | Importar productos | Archivo CSV (Excel → "Guardar como CSV"), vista previa con errores por fila, alta o actualización por código de barras | ✅ |
| 5 | Atajos en Vender | F2 cobrar, F4 método de pago, F6 paga con, F9 vaciar, Esc limpiar búsqueda | ✅ |
| 6 | Auditoría | Registro de anulaciones, correcciones de arqueo y cambios de precio, con usuario y fecha | ✅ |
| 7 | Paginación | Historial de cajas paginado (ventas y compras ya se listan por día; auditoría tiene tope) | ✅ |

## Fase 2: instalación (necesita tu OK porque toca la configuración de la PC)

| # | Paso | Qué incluye |
|---|------|-------------|
| 8 | Un solo programa ✅ | El backend sirve también el frontend: `empaquetar.ps1` arma `instalacion\` con el .jar e `iniciar.bat` |
| 9 | Arranque automático | Que se inicie al prender la PC (tarea programada o servicio de Windows) |
| 10 | Backups diarios ✅ | El propio sistema hace `BACKUP DATABASE` todos los días a las 23:30 y a pedido desde *Mi cuenta* (no toca la configuración de la PC) |

## Fase 3: necesita decisiones o cuentas tuyas

- **Facturación electrónica ARCA**: certificado digital, punto de venta para webservices y CUIT de prueba para homologar.
- **Cobro con QR de Mercado Pago**: cuenta de Mercado Pago y credenciales de prueba.
- **Cuenta corriente de clientes (fiado)**: definir límites, si se cobra interés, quién puede fiar.
- **Respaldo del código en GitHub** (repositorio privado).
