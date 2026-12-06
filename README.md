# EriKiosco

API REST para gestionar un kiosco: productos, proveedores, compras, ventas, caja con arqueo y reportes.

**Stack:** Java 17+ · Spring Boot 3.3 · Spring Security (JWT) · JPA/Hibernate · SQL Server o PostgreSQL · Flyway

## Cómo levantarlo

1. **Base de datos.** Necesitás SQL Server con una base `EriKiosco` y un usuario con permisos de `db_owner` sobre ella.
   Las tablas las crea y actualiza Flyway solo, al arrancar (scripts en `src/main/resources/db/migration`).
2. **Configuración.** Copiá `src/main/resources/application-local.properties.example` como
   `application-local.properties` y completá la conexión (la clave JWT es opcional: si falta se genera
   sola y se guarda en `logs/jwt-secret.txt`). Ese archivo no se versiona.
   También se puede configurar con variables de entorno: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`.
3. **Arrancar:**
   ```bash
   ./mvnw spring-boot:run
   ```
4. **Probar:** abrí <http://localhost:8080/swagger-ui.html>, hacé login en `POST /usuarios/login`,
   copiá el `token` de la respuesta y pegalo en el botón **Authorize**.

> **Base vacía:** la pantalla de inicio de sesión pide crear el primer ADMIN (usuario y contraseña) y entra
> directo. También se puede crear al arrancar con `ADMIN_NOMBRE` y `ADMIN_CONTRASENA`.

## En la nube

La versión para usar desde la Chromebook (o cualquier navegador) va en un contenedor Docker con PostgreSQL.
Pasos, proveedores y costos: [docs/PUBLICAR.md](docs/PUBLICAR.md). Manual para quien lo usa: [docs/MANUAL.md](docs/MANUAL.md).
Si querés costo **$0**, está la guía completa para Oracle Cloud Always Free (Docker + PostgreSQL + HTTPS
automático + respaldos): [docs/ORACLE.md](docs/ORACLE.md).

## Usarlo en el kiosco (un solo programa)

Para el uso diario no hace falta levantar el frontend aparte: el backend sirve también la aplicación web.

1. Armar la versión: `powershell -ExecutionPolicy Bypass -File .\empaquetar.ps1` (compila todo y deja
   `instalacion\EriKiosco.jar` e `instalacion\iniciar.bat`).
2. Copiar `application-local.properties` a la carpeta `instalacion\` (el .jar no lo lleva adentro porque tiene la
   contraseña de la base y la clave JWT).
3. Ejecutar `instalacion\iniciar.bat`: abre <http://localhost:8080> en el navegador.

Hace falta Java 17 o más en esa PC. `GET /estado` responde si el servidor y la base están funcionando
(`200`) o si la base no responde (`503`); con eso se puede configurar un monitoreo externo
([docs/MONITOREO.md](docs/MONITOREO.md)).

**Copias de seguridad.** Mientras el sistema está abierto hace un backup completo de la base todos los días a las
23:30 (`BACKUP DATABASE`, por la misma conexión). El archivo queda en la carpeta de backups de SQL Server; en
*Mi cuenta* (ADMIN) se ven los últimos y se puede hacer uno en el momento. Se configura con `BACKUP_AUTOMATICO`,
`BACKUP_CRON` y `BACKUP_CARPETA`. SQL Server no borra los viejos: conviene copiar el último a otro lado cada tanto.

**Respaldo y diagnóstico.** Desde *Mi cuenta* (ADMIN) también se descarga un ZIP con todos los datos en CSV
(`GET /backups/exportar`, para el contador o para guardar en Drive) y un ZIP de diagnóstico (`GET /diagnostico`)
con la versión, la configuración sin secretos y las últimas líneas del log. El log se guarda en
`logs/erikiosco.log`, rota a los 5 MB y conserva 7 archivos (`LOG_ARCHIVO` cambia la ruta).

En la nube, el backup de la base lo hace el proveedor; el respaldo en CSV y el diagnóstico funcionan igual.

**Monitoreo.** `GET /estado` prueba también la base de datos y responde `200` o `503`. Con eso, un servicio
externo gratuito (UptimeRobot) avisa por mail o Telegram si el sistema se cae. Pasos y límites:
[docs/MONITOREO.md](docs/MONITOREO.md).

## Roles

| Puede… | CAJERO | ADMIN |
|---|:---:|:---:|
| Consultar productos, promociones y proveedores | ✔ | ✔ |
| Abrir y cerrar la caja, ver la caja actual | ✔ | ✔ |
| Registrar y consultar ventas y compras | ✔ | ✔ |
| Ver su perfil y cambiar su contraseña | ✔ | ✔ |
| Anular ventas y compras | | ✔ |
| Gestionar usuarios, productos, promociones y proveedores | | ✔ |
| Historial de cajas (y corregir un arqueo ya cerrado) y reportes | | ✔ |

Siempre tiene que quedar al menos un ADMIN activo.

## Si alguien olvida la contraseña

No hay email, así que la recuperación es local:

1. **Un ADMIN genera un código** en *Usuarios* (botón del escudito en la fila del usuario). Se muestra **una sola
   vez**, vence a las 24 horas y se bloquea después de 5 intentos fallidos.
2. **El usuario lo usa** en *¿Olvidaste tu contraseña?* → *Tengo un código*: usuario + código + contraseña nueva.
3. **Aviso por WhatsApp (opcional).** Si se configura `erikiosco.whatsapp.telefono` y `erikiosco.whatsapp.apikey`
   (servicio gratuito CallMeBot), el código se manda solo a ese número fijo del kiosco cuando el ADMIN lo genera,
   así lo ve aunque no esté frente a la computadora. El código **sigue apareciendo en pantalla**: si no hay
   internet o el envío falla, la recuperación funciona igual.
4. **Última vía (solo ADMIN).** Si nadie puede entrar, se define `erikiosco.recuperacion.clave` (o la variable
   `RECUPERACION_CLAVE`) y en la pestaña *Soy ADMIN* se resetea la contraseña de un ADMIN con esa clave.
   Si queda vacía, esa vía queda deshabilitada.

Todo queda registrado en *Auditoría*: `GENERAR_CODIGO_RECUPERACION`, `ENVIAR_CODIGO_WHATSAPP`,
`RECUPERAR_CONTRASENA` y `RECUPERAR_ADMIN`.

## Un día en el kiosco

```http
POST /usuarios/login           {"nombre": "...", "contrasena": "..."}   → token
POST /caja/abrir               {"montoInicial": 10000}
GET  /productos/codigo/7790001                                          → producto escaneado
POST /ventas                   {"metodoPago": "EFECTIVO", "items": [{"productoId": 1, "cantidad": 2}],
                                "promociones": [{"promocionId": 1, "cantidad": 1}]}
GET  /caja/actual                                                       → totales en vivo
POST /caja/cerrar              {"efectivoContado": 16700, "observaciones": "..."}  → arqueo
```

Reglas que aplica el servidor:

- **Ventas.** El precio sale de la base, no del cliente, y el total lo calcula el servidor.
  Se controla y descuenta el stock en una sola transacción: si un producto no alcanza, no se registra nada.
  Hace falta una caja abierta.
- **Promociones.** Un combo de productos a precio fijo, con vigencia opcional. Al venderla se descuenta el stock de
  cada producto, y el precio promocional se reparte entre los renglones en proporción al precio regular
  (así anular la venta y los reportes por producto siguen funcionando igual).
- **Actualización de precios.** Un porcentaje (positivo o negativo) aplicado en bloque a todos los productos activos,
  a una categoría o a un proveedor, con redondeo hacia arriba a $1, $10, $50 o $100. Primero se pide la vista previa
  (no guarda nada) y después se aplica a los productos elegidos, mandando el precio que se vio: si alguno cambió
  mientras tanto, o si el mismo pedido llega dos veces, no se modifica ninguno.
- **Importar productos.** Desde un CSV (Excel → CSV). Cada fila se busca por código de barras o, si no tiene, por
  nombre: si existe se actualiza (las celdas vacías no cambian nada y el stock no se toca), si no se da de alta.
  Primero se ve qué pasará con cada fila; si alguna tiene errores no se importa ninguna.
- **Compras.** Suman stock. El precio unitario es el costo que cobró el proveedor, y pasa a ser el costo del producto.
- **Costos y ganancia.** Cada renglón vendido guarda el costo del producto en ese momento (como guarda el precio).
  Los reportes muestran la ganancia bruta y el margen solo sobre lo vendido con costo conocido, e informan aparte
  cuánto se vendió de productos sin costo. Anular una compra no cambia el costo del producto.
- **Movimientos de caja.** Ingresos y egresos de efectivo que no son ventas (pago a un proveedor, retiro, cambio).
  Entran en el efectivo esperado: monto inicial + ventas en efectivo + ingresos − egresos. No se puede sacar más
  efectivo del que hay. Una compra marcada "pagada con la caja" genera su egreso; si se anula la compra con la caja
  todavía abierta, la plata vuelve. Solo el ADMIN anula movimientos, y solo con la caja abierta.
- **Auditoría.** Queda registrado quién y cuándo anuló ventas, compras o movimientos de caja, corrigió un arqueo,
  cambió precios (uno o en bloque), importó productos o modificó usuarios. Se consulta en *Auditoría* (solo ADMIN).
- **Anular.** Las ventas y compras no se editan ni se borran: se anulan y el stock se revierte.
  Una compra no se puede anular si eso dejaría algún stock en negativo (porque esa mercadería ya se vendió).
- **Caja.** Solo puede haber una abierta. Al cerrar se compara el efectivo esperado
  (monto inicial + ventas en efectivo) con el contado y se guarda la diferencia. Un ADMIN puede corregir después
  el contado y las observaciones de una caja cerrada; la diferencia se recalcula.
- **Métodos de pago:** `EFECTIVO`, `DEBITO`, `CREDITO`, `TRANSFERENCIA`, `QR`.

Todos los errores tienen el mismo formato:

```json
{ "timestamp": "...", "status": 409, "mensaje": "Stock insuficiente de Alfajor (disponible: 3)" }
```

| Código | Cuándo |
|---|---|
| 400 | Datos inválidos (con detalle por campo en `errores`) |
| 401 | Sin token, token vencido o credenciales incorrectas |
| 403 | El rol no tiene permiso |
| 404 | No existe lo que se pidió |
| 409 | Se viola una regla de negocio (stock, caja, nombre repetido…) |

## Endpoints

| Recurso | Endpoints |
|---|---|
| Usuarios | `POST /usuarios/login` · `GET/POST /usuarios/primer-admin` (público, solo con la base vacía) · `POST /usuarios/solicitar-cuenta` (público, queda inactivo) · `POST /usuarios/recuperacion` · `POST /usuarios/recuperacion/admin` · `GET /usuarios/me` · `PUT /usuarios/me/contrasena` · `GET/POST /usuarios` · `GET/PUT /usuarios/{id}` · `PUT /usuarios/{id}/contrasena` · `POST /usuarios/{id}/codigo-recuperacion` · `PATCH /usuarios/{id}/activar\|desactivar` |
| Productos | `GET /productos?buscar=&soloActivos=` · `GET /productos/{id}` · `GET /productos/codigo/{codigo}` · `GET /productos/stock-bajo` · `POST /productos` · `PUT /productos/{id}` · `PATCH /productos/{id}/activar\|desactivar` |
| Promociones | `GET /promociones?soloVigentes=` · `GET /promociones/{id}` · `POST /promociones` · `PUT /promociones/{id}` · `PATCH /promociones/{id}/activar|desactivar` |
| Proveedores | `GET/POST /proveedores` · `GET/PUT /proveedores/{id}` · `PATCH /proveedores/{id}/activar\|desactivar` |
| Ventas | `POST /ventas` · `GET /ventas?fecha=AAAA-MM-DD` · `GET /ventas/{id}` · `PATCH /ventas/{id}/anular` |
| Compras | `POST /compras` · `GET /compras?fecha=AAAA-MM-DD` · `GET /compras/{id}` · `PATCH /compras/{id}/anular` |
| Caja | `POST /caja/abrir` · `GET /caja/actual` · `POST /caja/cerrar` · `GET /caja?pagina=&tamano=` · `GET /caja/{id}` · `PUT /caja/{id}/arqueo` |
| Movimientos de caja | `POST /caja/movimientos` · `PATCH /caja/movimientos/{id}/anular` |
| Auditoría | `GET /auditoria?desde=&hasta=` |
| Reportes | `GET /reportes/ventas?desde=&hasta=` · `GET /reportes/productos-mas-vendidos?desde=&hasta=&limite=` |
| Sistema | `GET /estado` (servidor + base; `200`/`503`) · `GET /estado/version` · `GET /diagnostico` (ADMIN) · `GET /backups/disponible` · `GET/POST /backups` (ADMIN) · `GET /backups/exportar` (ADMIN) |

El detalle de cada uno (campos, validaciones y ejemplos) está en Swagger.

## Frontend

En `frontend/` hay una aplicación **Angular 19 + Bootstrap 5** para usar el sistema desde el navegador:

- **Venta rápida:** escanear o buscar productos, carrito, método de pago y vuelto. Atajos: <kbd>F2</kbd> cobrar,
  <kbd>F4</kbd> cambiar método de pago, <kbd>F6</kbd> paga con, <kbd>F9</kbd> vaciar, <kbd>Esc</kbd> limpiar la búsqueda.
- **Ticket:** comprobante no fiscal para impresora térmica de 58 u 80 mm, desde Vender (o automático al cobrar) y desde
  Ventas. El nombre del negocio, el encabezado y el ancho se configuran en *Mi cuenta* y quedan guardados en esa PC.
- **Caja:** apertura, totales en vivo y cierre con arqueo.
- **Historial** de ventas y compras, y registro de mercadería recibida.
- **ADMIN:** productos (con alerta de stock bajo y aumento de precios en bloque) y promociones, proveedores, usuarios y reportes.

```bash
cd frontend
npm install
npm start        # http://localhost:4200 (con el backend corriendo en :8080)
```

Más detalle en [frontend/README.md](frontend/README.md).

## Tests

```bash
./mvnw test     # unitarios: rápidos, no necesitan base de datos
./mvnw verify   # además los de integración, contra SQL Server
```

Los tests de integración usan la base **`EriKiosco_test`** (se puede cambiar con `DB_URL_TEST`). En cada corrida
la vacían y la recrean con Flyway, y por seguridad se niegan a correr contra una base cuyo nombre no termine en `_test`.
Para crearla una única vez:

```sql
CREATE DATABASE EriKiosco_test;
USE EriKiosco_test;
CREATE USER erikiosco_user FOR LOGIN erikiosco_user;
ALTER ROLE db_owner ADD MEMBER erikiosco_user;
```

## Cambios en la base de datos

Funciona con **SQL Server** (desarrollo) y **PostgreSQL** (la nube): el driver se elige por la URL y Flyway usa
`db/migration/sqlserver` o `db/migration/postgresql`. En PostgreSQL el esquema arranca en un único `V8` equivalente
a las V1–V8 de SQL Server; **cada migración nueva (V9 en adelante) hay que escribirla para las dos bases.**
Los tests de integración corren el mismo flujo contra las dos (`FlujoKioscoIT` y `FlujoKioscoPostgresIT`, este con
un PostgreSQL embebido que no requiere instalar nada).


Nunca se modifica la base a mano ni con Hibernate (`ddl-auto=none`). Cada cambio es un script nuevo
`V<n>__descripcion.sql` en `src/main/resources/db/migration`. Flyway lo aplica una sola vez al arrancar y
registra la versión en la tabla `flyway_schema_history`. Un script ya aplicado no se edita: se agrega otro.

## Pendiente / ideas

- Guardar el costo de cada producto para calcular márgenes
- Registrar egresos de la caja (pagos a proveedores en efectivo, retiros)
- Paginación en los listados de ventas y compras
