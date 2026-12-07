# EriKiosco en Railway (hosting pago, ~USD 10 al mes)

Railway es la forma más corta de tener EriKiosco en internet: no hay servidor que administrar, el HTTPS y la
dirección salen solos, la base PostgreSQL es gestionada y cada `git push` publica la versión nueva.

El kiosco entra desde la Chromebook o el celular con esa dirección. No se instala nada en los equipos.

## Cuánto sale

| Concepto | Precio |
|---|---|
| Plan **Hobby** | USD 5 por mes (incluye USD 5 de consumo) |
| Memoria de la app y de la base | ~USD 10 por GB por mes |
| CPU | ~USD 20 por vCPU por mes (la app usa muy poco) |
| **Total realista** | **USD 10 a 12 por mes** |

La app ocupa unos 0,5 GB de memoria y la base otros 0,5 GB, por eso el total ronda los USD 10.

> **El plan Free no sirve para producción:** los servicios se duermen por inactividad y la primera venta del día
> tardaría casi un minuto en abrir. Para un kiosco eso no es aceptable.

**Fijá un límite de consumo** en el panel (por ejemplo USD 15). Así, si algo se dispara, Railway frena en vez de
facturar de más.

---

## Qué necesitás

- Cuenta en <https://railway.com> (se entra con GitHub).
- Acceso al repositorio privado `404909-Araujo/EriKiosco`.
- Una tarjeta para el plan Hobby (Railway cobra por Stripe: acepta débito y crédito comunes, no prepagas).
- 20–30 minutos la primera vez.

---

## Paso 1: cuenta y plan

1. Entrá a <https://railway.com> → **Login with GitHub**.
2. Pasá al plan **Hobby**: en el panel, **Settings → Billing** (o el botón **Upgrade**).
3. Cargá la tarjeta y, en la misma pantalla, activá un **límite de uso mensual**.

---

## Paso 2: crear el proyecto desde GitHub

1. **New Project → Deploy from GitHub repo**.
2. Autorizá la aplicación de Railway en GitHub y elegí `404909-Araujo/EriKiosco`.
3. Railway detecta el `Dockerfile` de la raíz y empieza a construir la imagen. La primera vez tarda
   **5 a 10 minutos** (compila Angular y Maven).
4. Si pide región, elegí la más cercana (US East suele andar bien; la diferencia de velocidad es imperceptible).

Mientras construye, va a fallar el chequeo de estado porque todavía no tiene base de datos. Es normal.

---

## Paso 3: agregar PostgreSQL

1. Dentro del proyecto, **Create** (o `Ctrl` + `K`) → **Database → Add PostgreSQL**.
2. Esperá a que el servicio de la base quede en **Deployed** (verde).

No hace falta abrir puertos ni crear usuarios: Railway genera la base, el usuario y la contraseña.

---

## Paso 4: conectar la app con la base

Entrá al servicio **de la aplicación** (el que tiene el nombre del repositorio, no el de Postgres) →
pestaña **Variables** → **New Variable**. Agregá estas cinco, con el valor **exacto**:

| Variable | Valor |
|---|---|
| `DB_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
| `DB_USER` | `${{Postgres.PGUSER}}` |
| `DB_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
| `JWT_SECRET` | (ver abajo) |
| `RECUPERACION_CLAVE` | (ver abajo) |

Cosas importantes:

- Todo lo que está entre `${{ }}` es una **referencia**: Railway lo reemplaza por el dato real de la base.
  Si al crear la base le pusiste otro nombre al servicio, usá ese nombre en lugar de `Postgres`.
- `JWT_SECRET` firma las sesiones. Tiene que quedar **fijo**: si cambia, todos los usuarios vuelven a entrar.
  Para generarlo, en PowerShell:
  ```powershell
  [Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Max 256 }))
  ```
- `RECUPERACION_CLAVE` es la clave maestra para recuperar la cuenta de un ADMIN si nadie puede entrar.
  Elegí algo largo y único, y **guardalo fuera del sistema** (papel o gestor de contraseñas).
- Opcional: `WHATSAPP_TELEFONO` y `WHATSAPP_APIKEY` si más adelante activás el aviso por CallMeBot.
  Sin esas variables la recuperación funciona igual, mostrando el código en pantalla.

Al guardar, Railway redeploya solo. En los **logs** del servicio tienen que aparecer las migraciones de Flyway
(`Successfully applied ... migrations`) y después `Started EriKioscoApplication`.

---

## Paso 5: dirección HTTPS

1. Servicio de la app → **Settings → Networking → Generate Domain**.
2. Queda algo como `https://erikiosco-production-1a2b.up.railway.app`.
3. Abrila: tiene que aparecer la pantalla de entrada.

No hace falta comprar dominio. Si algún día querés uno propio (`kiosco.tudominio.com`), se agrega en la misma
pantalla con **Custom Domain** y un registro CNAME en el proveedor del dominio.

---

## Paso 6: crear el primer ADMIN

1. En la pantalla de entrada, elegí **crear el primer administrador**.
2. Poné nombre y contraseña. El navegador puede recordar el usuario; la contraseña la administra Chrome,
   la app no la guarda.
3. Entrá y comprobá:
   - `https://TU-DIRECCION/estado` → `{"estado":"ok", ...}`
   - `https://TU-DIRECCION/estado/version` → la versión que está corriendo.
4. Creá los usuarios del kiosco desde **Usuarios** (los que se registran solos quedan pendientes de aprobación).

---

## Paso 7: respaldos

Son dos capas, y conviene tener las dos:

**1. Respaldos automáticos de Railway**

1. Servicio **Postgres** → **Settings → Backups**.
2. Activá **Daily** (se guardan 6 días) y **Weekly** (27 días).
3. También podés crear uno manual antes de una actualización importante.

**2. Una copia fuera de Railway**

Railway guarda los respaldos en su propia infraestructura. Para no depender de un solo proveedor, una vez por mes
bajá un volcado de la base y guardalo en OneDrive o en un pendrive. La base de un kiosco pesa pocos MB.

Si tu plan no muestra la pestaña **Backups**, avisame y armamos un servicio programado que haga el volcado
automático a un almacenamiento externo.

---

## Paso 8: monitoreo

1. Creá una cuenta gratis en <https://uptimerobot.com>.
2. **Add New Monitor**:
   - Tipo: **HTTP(s)**
   - URL: `https://TU-DIRECCION/estado`
   - Intervalo: **5 minutos**
   - Alerta: tu correo
3. Listo: si la app o la base se caen, llega un mail. El detalle está en [MONITOREO.md](MONITOREO.md).

---

## Cómo actualizar la app

- **Automático:** cada `git push` a `master` dispara una compilación y un despliegue nuevo. Si el chequeo de
  estado falla, Railway mantiene la versión anterior andando.
- **Manual:** **Deployments → Redeploy**.
- **Volver atrás:** **Deployments**, elegí el despliegue anterior y tocá **Redeploy**.

Las migraciones de Flyway corren solas al arrancar. Nunca borres el volumen de Postgres: ahí están los datos.

---

## Problemas comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| El build falla en `npm` o `mvn` | Error de compilación | Mirá los **Build Logs**; el mismo error aparece con `npm run build` local |
| `Unable to obtain connection from database` | `DB_URL`, `DB_USER` o `DB_PASSWORD` mal | Revisá las referencias `${{Postgres.…}}` y que el servicio se llame igual |
| `502` o "Application failed to respond" | La app no arrancó | Mirá los **Deploy Logs**; casi siempre es una variable faltante |
| `/estado` responde 503 | La app está bien pero la base no | Revisá el servicio Postgres y su consumo de memoria |
| Se cerraron todas las sesiones | Cambió `JWT_SECRET` | Dejalo fijo y volvé a entrar |
| El primer admin ya existe | La base ya tenía usuarios | Entrá con ese usuario o usá "¿Olvidaste tu contraseña?" |

---

## Qué NO hacer

- No uses el plan **Free** para el kiosco: se duerme.
- No borres el **volumen** de PostgreSQL: se pierden las ventas, el stock y la caja.
- No cambies `JWT_SECRET` sin motivo.
- No pongas la contraseña de la base ni la clave de recuperación en el repositorio.
