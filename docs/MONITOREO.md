# Monitoreo de caídas

El objetivo es simple: **enterarte vos antes que el kiosquero** si el sistema deja de funcionar. Un servicio
externo (gratis) entra a la app cada 5 minutos desde internet y avisa por mail o Telegram si no responde.

## Qué se vigila

| Qué | Cómo |
|---|---|
| El servidor está en línea | Pide `https://TU-DIRECCION/estado` y espera una respuesta 200 |
| La base de datos responde | `GET /estado` hace una consulta real (`SELECT 1`) antes de contestar |
| El HTTPS funciona | El chequeo usa `https://`, así que si el certificado falla también avisa |
| Velocidad | El panel muestra el tiempo de respuesta y el historial de caídas |

`GET /estado` devuelve algo así:

```json
{
  "estado": "ok",
  "mensaje": "Servidor y base de datos funcionando",
  "version": "0.9.8",
  "baseDeDatos": "ok",
  "tiempoBaseMs": 3,
  "horaDelServidor": "2026-12-05 10:00:00"
}
```

Si la base no responde, el servidor contesta **503** con `"estado": "error"` y `"baseDeDatos": "error"`.
La respuesta no incluye datos del negocio ni detalles internos del error (esos quedan en `logs/erikiosco.log`).

## Qué NO se vigila

- **El internet del kiosco.** El chequeo viene de afuera: si se corta la conexión del local, la app sigue "arriba".
  Para eso está la franja roja de "sin conexión" que muestra la propia app.
- **Errores internos.** Si el servidor responde pero una venta falla, el monitor no lo ve. Para eso están el
  diagnóstico y el log (`docs/MANUAL.md`, menú *Ayuda*).
- **Datos mal cargados o precios equivocados.** No es su trabajo.
- **No arregla nada.** Solo avisa; la recuperación la hacés vos o el proveedor.
- **No reemplaza los respaldos.** Son cosas distintas.

## Configurarlo (UptimeRobot, plan gratuito)

1. Entrar a <https://uptimerobot.com> y crear una cuenta gratis (no pide tarjeta).
2. **Add New Monitor**:
   - **Monitor Type:** `HTTP(s)`
   - **Friendly Name:** `EriKiosco`
   - **URL:** `https://TU-DIRECCION/estado` (la dirección que da Railway/Render)
   - **Monitoring Interval:** `5 minutes`
   - **Alert Contacts To Notify:** tu mail (y el del kiosquero, si querés)
3. **Create Monitor.** En unos minutos el panel tiene que mostrar el monitor en verde y el historial de respuesta.

> Si querés además comprobar el contenido de la respuesta, creá el monitor con tipo **Keyword** y usá la palabra
> `"estado":"ok"`. Es opcional: con `HTTP(s)` ya alcanza para detectar caídas y errores 503.

### Telegram (opcional, avisa al instante)

En UptimeRobot: **My Settings → Alert Contacts → Add Alert Contact → Telegram** y seguí el botón que vincula tu
cuenta. Después agregá ese contacto al monitor. Es gratis y más rápido que el mail.

### Página de estado (opcional)

UptimeRobot permite publicar una página con el historial (`Status Pages`). Sirve para que el kiosquero vea si el
problema es general o solo de su equipo.

## Probarlo

1. Abrir `https://TU-DIRECCION/estado` en el navegador: tiene que verse el JSON con `"estado": "ok"`.
2. En UptimeRobot, usar el botón de **prueba de notificación** del contacto (si no aparece, cambiá la URL del
   monitor por una ruta inexistente, esperá 5–10 minutos y volvé a la URL correcta).

## Cuando llega una alerta

1. Abrir `https://TU-DIRECCION/estado` desde el celular (con datos, no con el wifi del kiosco).
2. **No responde nada:** el servidor está caído. Mirar el panel del proveedor, el estado del servicio y los logs;
   reiniciar el servicio si hace falta.
3. **Responde 503 con `"baseDeDatos": "error"`:** el problema es la base. Revisar el estado del PostgreSQL en el
   panel del proveedor; los datos están a salvo en los backups administrados.
4. **Responde 200 pero el kiosco dice que no anda:** el problema es la conexión del local (no el servidor). Revisar
   el wifi/datos del celular o la Chromebook.
5. Si el proveedor tiene una caída general, avisa en su página de estado: no hay nada que hacer salvo esperar.

## Límites y costo

- **Costo:** $0 con el plan gratuito de UptimeRobot (hasta 50 monitores, chequeo cada 5 minutos).
- **Demora:** puede pasar hasta ~5–10 minutos desde la caída hasta el aviso.
- **Si la base está caída**, `/estado` puede tardar hasta ~30 segundos en contestar (lo que espera el pool de
  conexiones antes de darse por vencido). La caída se detecta igual, solo que el aviso puede demorar un poco más.
- **Versión visible:** `/estado` muestra la versión del programa. Es útil para soporte y no expone datos del negocio.
