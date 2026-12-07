# Plan de traspaso a un cliente

El sistema va a usarlo otra persona, desde una **Chromebook o un celular**. Eso cambia el problema: en esos
equipos no se instala nada, así que la aplicación va en internet (Docker + PostgreSQL administrado, ver
[PUBLICAR.md](PUBLICAR.md)) y el cliente solo abre una dirección y la instala como app.

Lo que sigue es lo que falta para que otra persona pueda usarlo sin que estés al lado, ordenado por impacto
y con lo que ya quedó hecho.

## Lo que ya estaba resuelto

| Tema | Estado |
|---|---|
| Un solo programa (backend sirve la web) | ✅ |
| Nube: Dockerfile, PostgreSQL, guía paso a paso | ✅ `docs/PUBLICAR.md` (pago) · `docs/ORACLE.md` (gratis) |
| Instalar como app en la Chromebook (PWA) | ✅ |
| Primeros pasos guiados en Inicio (proveedor, productos, caja, venta) | ✅ |
| Ticket configurable con prueba de impresión | ✅ *Mi cuenta* |
| Roles, caja, arqueo, promociones, auditoría | ✅ |
| Recuperar contraseña (código + clave maestra + WhatsApp) | ✅ |
| Backup automático diario con SQL Server | ✅ (no aplica en la nube: lo hace el proveedor) |

## Fase A — soporte y confianza (hecho)

| # | Qué | Por qué | Estado |
|---|---|---|---|
| A1 | **Diagnóstico descargable** (ADMIN): ZIP con versión, conteos, configuración sin secretos y las últimas líneas del log | Cuando algo falla, el cliente te manda un archivo y vos ves qué pasó, sin acceso remoto | ✅ `GET /diagnostico` |
| A2 | **Log a archivo** con rotación (5 MB × 7) | Sin esto no hay nada que diagnosticar | ✅ `logs/erikiosco.log` |
| A3 | **Respaldo descargable** (ADMIN): ZIP con un CSV por tabla + instructivo | El respaldo de la base lo hace el proveedor; esto le da al cliente *su* copia, y sirve para el contador | ✅ `GET /backups/exportar` |
| A4 | **Pantalla de Ayuda** dentro de la app | El manual deja de ser un archivo que nadie encuentra | ✅ menú *Ayuda* |
| A5 | **Aviso de "sin internet"** visible | En la nube, si se corta internet no se puede vender: hay que decirlo claro y no dejar que falle en silencio | ✅ franja roja |
| A6 | **Versión a la vista** | Para saber qué está corriendo cuando pide soporte | ✅ `GET /estado/version` en *Ayuda* |
| A7 | **Monitoreo de caídas**: `/estado` prueba servidor y base (200/503) y guía para un chequeo externo gratis | Enterarse antes que el cliente si el sistema se cae | ✅ `GET /estado` + `docs/MONITOREO.md` |

## Fase B — primer arranque sin tocar archivos (hecho)

| # | Qué | Nota | Estado |
|---|---|---|---|
| B1 | Asistente web de primer arranque: si no hay usuarios, la pantalla de login pide crear el ADMIN | Reemplaza `ADMIN_NOMBRE`/`ADMIN_CONTRASENA` | ✅ `GET/POST /usuarios/primer-admin` |
| B2 | Generar el `JWT_SECRET` solo si no está definido | Se guarda en `logs/jwt-secret.txt` y se reutiliza al reiniciar | ✅ `SecretoJwt` |
| B3 | Pedido de cuenta de cajero desde el login, con aprobación del ADMIN | Queda inactiva hasta que un ADMIN la activa en *Usuarios* | ✅ `POST /usuarios/solicitar-cuenta` |

## Fase D — mejoras pedidas por el kiosquero

| # | Qué | Estado |
|---|---|---|
| D1 | Borradores de venta, compra y alta de producto o proveedor por usuario (se recuperan al volver) | ✅ |
| D2 | Productos de compra filtrados por el proveedor elegido | ✅ |
| D3 | Forma de pago de la compra: efectivo de la caja (genera egreso), transferencia u otro/a cuenta | ✅ |
| D4 | Reporte de gastos: compras, otros egresos de caja, salidas y compras por proveedor | ✅ `GET /reportes/gastos` |
| D5 | Promociones: "Tiene vencimiento" y "Termina al agotarse el stock" | ✅ |
| D6 | Ajuste de stock sin venta (consumo propio, rotura, vencimiento): descuenta stock, no toca la caja y registra el valor al costo | ✅ `GET/POST /ajustes-stock` |
| D7 | Venta y compra por caja o por unidad, con stock guardado en unidades | ✅ |

## Fase C — lo que no se puede resolver desde el código

| Tema | Por qué queda afuera |
|---|---|
| Restaurar la base desde la app | En PostgreSQL administrado la restauración la hace el proveedor (Railway/Render) con un botón. Hacerlo desde la app es más riesgo que beneficio |
| Facturación fiscal (ARCA/AFIP) | Es otro desarrollo y una obligación legal aparte. **El sistema no factura** |
| Impresora térmica | Se configura en la Chromebook (destino de impresión). Queda documentado en la Ayuda |
| Dominio propio y HTTPS | Se resuelve en el panel del proveedor. En la opción Oracle queda automático con Caddy (`docs/ORACLE.md`) |

El **monitoreo de caídas** ya no está acá: el endpoint y la guía quedaron hechos (Fase A, A7). Solo falta crear la
cuenta externa y cargar la dirección cuando se publique, siguiendo [MONITOREO.md](MONITOREO.md).

## Cómo se prueba

- `mvn test`: unitarios de los servicios nuevos (ZIP, CSV, escaping, columnas sin secretos, estado de la base).
- `mvn verify`: integración contra la base.
- En el navegador: con la base vacía, crear el ADMIN desde la pantalla de entrada; después descargar el diagnóstico,
  descargar el respaldo, abrir la Ayuda y cortar la red para ver el aviso.
