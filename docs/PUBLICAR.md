# Publicar EriKiosco en la nube

La app (pantalla + API) va en **un solo contenedor** (`Dockerfile`) y necesita una base **PostgreSQL**.
Cualquier proveedor que corra una imagen Docker sirve. Antes de publicar, correr los tests: `./mvnw verify`.

## Qué proveedor elegir (precios orientativos, noviembre de 2026)

Para un kiosco importa que **esté siempre encendido** (un plan que "se duerme" tarda 30–50 s en responder la primera
venta después de un rato sin uso) y que **la base tenga backups**.

| Opción | Costo aprox. | A favor | En contra |
|---|---|---|---|
| **Railway** (recomendado) | desde USD 5/mes (plan Hobby, se cobra por uso) | App y PostgreSQL en el mismo lugar, siempre encendido, publica directo desde el `Dockerfile` | Sin plan gratis permanente; si usa más memoria puede pasar un poco de USD 5 |
| Render | ~USD 13–14/mes (servicio Starter + Postgres básico) | El más "llave en mano", Postgres administrado | Más caro; el plan gratis se duerme |
| Fly.io | ~USD 4–6/mes con un Postgres propio | Barato | El Postgres administrado es caro; con uno propio los backups son tuyos |
| Servidor propio (Hetzner, etc.) + `docker compose` | ~EUR 5–6/mes | El más barato por lo que da | Mantener el servidor (actualizaciones, seguridad, backups) queda a tu cargo |

Los precios cambian seguido: confirmarlos en la página de cada proveedor antes de pagar.

## Pasos (Railway; en otros proveedores es parecido)

1. **Código en GitHub** (repositorio privado). Railway publica desde ahí y vuelve a publicar solo con cada `git push`.
2. Crear un proyecto en Railway → **Deploy from GitHub repo** → elegir el repositorio. Detecta el `Dockerfile`.
3. En el mismo proyecto: **New → Database → PostgreSQL**.
4. En el servicio de la app, **Variables**:

   | Variable | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://HOST:PUERTO/BASE` (armarla con los datos que muestra la base de Railway; ojo: tiene que empezar con `jdbc:`) |
   | `DB_USER` / `DB_PASSWORD` | usuario y contraseña de esa base |
   | `JWT_SECRET` | una clave nueva (ver abajo). Si se cambia, todos tienen que volver a iniciar sesión |
   | `ADMIN_NOMBRE` / `ADMIN_CONTRASENA` | tu usuario de soporte; se crea solo la primera vez, con la base vacía |

   `SPRING_PROFILES_ACTIVE=prod` y el puerto (`PORT`) ya vienen resueltos en la imagen.
5. **Settings → Networking → Generate Domain**: da una dirección `https://algo.up.railway.app` (se puede poner un
   dominio propio después).
6. Entrar con el usuario de soporte → *Usuarios* → crear el ADMIN de ella y los cajeros → *Mi cuenta* → configurar el
   ticket con el nombre del kiosco.
7. En la Chromebook: abrir la dirección en Chrome → menú ⋮ → **Instalar EriKiosco**.

**Generar la clave JWT** (PowerShell):

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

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
- `GET /estado` responde si el servidor está levantado.
