# Publicar EriKiosco en la nube

La app (pantalla + API) va en **un solo contenedor** (`Dockerfile`) y necesita una base **PostgreSQL**.
Cualquier proveedor que corra una imagen Docker sirve. Antes de publicar, correr los tests: `./mvnw verify`.

## Qué proveedor elegir (precios orientativos, noviembre de 2026)

Para un kiosco importa que **esté siempre encendido** (un plan que "se duerme" tarda 30–50 s en responder la primera
venta después de un rato sin uso) y que **la base tenga backups**.

| Opción | Costo aprox. | A favor | En contra |
|---|---|---|---|
| **Railway** (recomendado) | ~USD 10/mes (plan Hobby USD 5 + consumo de la app y la base) | App y PostgreSQL en el mismo lugar, siempre encendido, publica directo desde el `Dockerfile` | Cobra en dólares; el plan gratis se duerme |
| Render | ~USD 13–14/mes (servicio Starter + Postgres básico) | El más "llave en mano", Postgres administrado | Más caro; el plan gratis se duerme |
| Fly.io | ~USD 4–6/mes con un Postgres propio | Barato | El Postgres administrado es caro; con uno propio los backups son tuyos |
| Servidor propio (Hetzner, etc.) + `docker compose` | ~EUR 5–6/mes | El más barato por lo que da | Mantener el servidor (actualizaciones, seguridad, backups) queda a tu cargo |

Los precios cambian seguido: confirmarlos en la página de cada proveedor antes de pagar.

> **¿Costo $0?** Se puede montar en una máquina Always Free de Oracle Cloud con Docker, PostgreSQL, HTTPS
> automático y respaldos. Guía completa: [ORACLE.md](ORACLE.md). Requiere administrar el servidor (Linux,
> actualizaciones, backups), a diferencia de Railway/Render.
>
> **Guía detallada de Railway:** [RAILWAY.md](RAILWAY.md) (cuenta, plan, base, respaldos y monitoreo, paso a paso).

## Pasos (Railway; en otros proveedores es parecido)

1. **Código en GitHub** (repositorio privado). Railway publica desde ahí y vuelve a publicar solo con cada `git push`.
2. Crear un proyecto en Railway → **Deploy from GitHub repo** → elegir el repositorio. Detecta el `Dockerfile`.
3. En el mismo proyecto: **New → Database → PostgreSQL**.
4. En el servicio de la app, **Variables**:

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
   | `DB_USER` | `${{Postgres.PGUSER}}` |
   | `DB_PASSWORD` | `${{Postgres.PGPASSWORD}}` |
   | `JWT_SECRET` | recomendado en la nube: si no se define se genera sola y, al republicar, se cierran las sesiones |
   | `RECUPERACION_CLAVE` | clave maestra para recuperar un ADMIN; sin ella esa vía queda deshabilitada |
   | `ADMIN_NOMBRE` / `ADMIN_CONTRASENA` | opcional; si no están, el primer ADMIN se crea desde la pantalla de entrada |

   Lo que está entre `${{ }}` es una referencia que Railway completa con los datos de la base (si el servicio de
   la base se llama distinto de `Postgres`, usá ese nombre). `SPRING_PROFILES_ACTIVE=prod` y el puerto ya vienen
   resueltos en la imagen.
5. **Settings → Networking → Generate Domain**: da una dirección `https://algo.up.railway.app` (se puede poner un
   dominio propio después).
6. Abrir la dirección: si la base está vacía pide **crear el administrador** (usuario y contraseña); si no, entrar
   con el usuario de soporte. Después, en *Usuarios*, crear el ADMIN de ella y los cajeros, y en *Mi cuenta*
   configurar el ticket con el nombre del kiosco.
7. En la Chromebook: abrir la dirección en Chrome → menú ⋮ → **Instalar EriKiosco**.
8. **Monitoreo (recomendado):** crear un chequeo externo gratis sobre `https://TU-DIRECCION/estado` para que
   avise por mail o Telegram si el sistema se cae. Pasos: [MONITOREO.md](MONITOREO.md).

**Generar la clave JWT** (PowerShell), solo si querés fijarla:

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

Si preferís no definirla, la app genera una sola vez y la guarda en `logs/jwt-secret.txt` dentro del contenedor.
Como en la nube ese archivo se pierde al republicar, conviene fijar `JWT_SECRET`: así las sesiones siguen valiendo.
En el servidor propio alcanza con guardar la carpeta `logs/` en un volumen.

## Actualizar

Hacer los cambios, correr `./mvnw verify` y `git push`. El proveedor arma la imagen nueva y la publica; la base se
actualiza sola al arrancar (Flyway). En la app de ella aparece *"Hay una versión nueva"* con un botón para recargar.

> Cada migración nueva (V9, V10…) se escribe **dos veces**: en `db/migration/sqlserver` y en `db/migration/postgresql`.

## Probar la versión de la nube en la compu

```bash
docker compose up --build
```

Queda en <http://localhost:8080> con PostgreSQL (usuario `admin`, contraseña `admin-prueba-123`, solo para pruebas).
`docker compose down -v` lo apaga y borra esa base de prueba.

## Si algo falla

- **Logs** del servicio en el panel del proveedor.
- **Se olvidó la contraseña:** entrar con el usuario de soporte → *Usuarios* → cambiar contraseña.
- **Demasiados intentos fallidos:** el usuario queda bloqueado 15 minutos (protege contra quien prueba contraseñas).
- `GET /estado` devuelve `200` si el servidor y la base funcionan, o `503` si la base no responde (ver
  [MONITOREO.md](MONITOREO.md)).
