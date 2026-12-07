# EriKiosco gratis en Oracle Cloud (Always Free)

Esta guía deja la app funcionando en internet, con **HTTPS y respaldos, sin costo mensual**, en una máquina
virtual de Oracle Cloud. Es la alternativa gratis a Railway/Render.

**Es trabajo de administrador, no del kiosquero.** Una vez terminado, el kiosco solo abre la dirección
`https://tu-dominio` en la Chromebook o el celular, igual que con cualquier proveedor pago.

## Qué necesitás

- Cuenta de Oracle Cloud. Para verificar la identidad pide una **tarjeta de crédito** (no sirve una de débito con PIN,
  virtual, prepaga ni de un solo uso). El plan Always Free no cobra: el cargo de verificación es temporal y se devuelve.
- 30–60 minutos la primera vez.
- Un cliente SSH. Windows ya trae uno (PowerShell).
- Opcional: un dominio gratis de DuckDNS para no depender de la IP.

> **Si la tarjeta se rechaza:** no es un problema del sistema. Oracle aplica su propia política de tarjetas.
> Probá con una tarjeta de crédito propia o de un familiar con autorización, habilitá en el banco las compras por
> internet y en el exterior, y verificá que tenga límite disponible. No insistas muchas veces con la misma tarjeta:
> puede quedar bloqueada. Si sigue fallando, las alternativas son un VPS argentino pagado con Mercado Pago o
> Railway (ver [PLAN-TRASPASO.md](PLAN-TRASPASO.md)).
>
> **No pases la cuenta a "Pay As You Go"** salvo que quieras pagar. Quedate en el plan **Always Free** y usá solo
> los recursos gratuitos (la instancia ARM y el disco de la guía).

**Qué incluye el plan Always Free:** hasta 4 CPU ARM y 24 GB de RAM en total, 200 GB de disco y 10 TB de
salida por mes. Para el kiosco alcanza con **2 CPU y 12 GB** y 100 GB de disco.

> **Ojo:** Oracle puede reclamar instancias Always Free que considera inactivas. Un kiosco con uso diario
> normalmente no cae en esa categoría, pero es un riesgo del plan gratis. Si necesitás garantía total,
> conviene un proveedor pago (Railway, ~USD 5/mes).

---

## Antes de crear la cuenta: la región principal

Cuando Oracle pide la **Home Region** (región principal) hay que elegir bien, porque **no se puede cambiar después**:
los recursos Always Free solo se pueden crear ahí.

En Sudamérica Oracle tiene São Paulo, Vinhedo, Santiago, Valparaíso y Bogotá. **No hay región en Argentina.**

| Región principal | Para qué |
|---|---|
| **Chile Central (Santiago)** — recomendada | La más cercana a Argentina (unos 50 ms) y menos congestionada que São Paulo |
| Brazil East (São Paulo) | Alternativa válida; muy usada, así que el ARM gratis suele estar sin capacidad |
| Chile West (Valparaíso) / Brazil Southeast (Vinhedo) | Sirven, pero tienen menos servicios disponibles |

> **No elijas una región de EE.UU. o Europa** solo por capacidad: la latencia pasa a 130–200 ms y la región queda
> fijada para siempre. Para un kiosco conviene Santiago.

Si al crear la instancia aparece **"Out of host capacity"**, no es un error de la cuenta: es falta temporal de
máquinas ARM gratis en esa región. Probá, en este orden: **1 OCPU / 6 GB** en vez de 2/12, otro *Availability
Domain*, y volvé a intentar más tarde (a veces tarda unas horas).

---

## Paso 1: crear la máquina virtual

1. Entrá a <https://cloud.oracle.com> y hacé login.
2. Menú ☰ → **Compute → Instances → Create instance**.
3. Completá:
   - **Name:** `erikiosco`
   - **Image:** **Canonical Ubuntu 24.04** (o 22.04).
   - **Shape:** **Ampere → VM.Standard.A1.Flex** → **2 OCPU** y **12 GB** de memoria.
   - **Boot volume:** 100 GB.
   - **Networking:** dejá el VCN que crea Oracle, con **public IPv4** asignada.
4. En **Add SSH keys**, generá un par o subí tu clave pública.
   En Windows, para generar una nueva:
   ```powershell
   ssh-keygen -t ed25519 -f $HOME\.ssh\erikiosco
   ```
   Subí el contenido de `$HOME\.ssh\erikiosco.pub`.
5. **Create**. Cuando termine, anotá la **Public IP address**.

> Si dice **"Out of capacity"** para ARM: probá con 1 OCPU / 6 GB, cambiá de Availability Domain o
> intentá más tarde. Es el problema más común del plan gratis.

---

## Paso 2: abrir los puertos en Oracle

La red de Oracle bloquea todo menos SSH. Hay que abrir 80 y 443.

1. Menú ☰ → **Networking → Virtual Cloud Networks** → tu VCN.
2. Entrá a la **Security List** del subnet público (suele llamarse *Default Security List*).
3. **Add Ingress Rules** dos veces:

   | Source CIDR | IP Protocol | Destination Port Range |
   |---|---|---|
   | `0.0.0.0/0` | TCP | `80` |
   | `0.0.0.0/0` | TCP | `443` |

4. Guardá. Si usás *Network Security Groups*, agregá las mismas reglas ahí.

> El puerto **22 (SSH)** ya está abierto. Más adelante conviene limitarlo a tu IP.

---

## Paso 3: abrir los puertos en Ubuntu

Las imágenes de Oracle traen `iptables` bloqueando lo que no sea SSH. Conectate y agregá las reglas:

```bash
ssh -i $HOME/.ssh/erikiosco ubuntu@IP_PUBLICA
```

```bash
sudo iptables -I INPUT 1 -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 1 -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save
```

Si dice que `netfilter-persistent` no existe:

```bash
sudo apt update && sudo apt install -y iptables-persistent
sudo netfilter-persistent save
```

Comprobá que quedaron arriba de las reglas de bloqueo:

```bash
sudo iptables -L INPUT -n --line-numbers
```

Si además tenés `ufw` activo (`sudo ufw status`), permití:

```bash
sudo ufw allow 80/tcp
sudo ufw allow 443/tcp
```

---

## Paso 4: instalar Docker

```bash
sudo apt update && sudo apt upgrade -y
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker $USER
newgrp docker
docker --version
docker compose version
```

`newgrp` abre una shell nueva con el grupo aplicado. Si no, cerrá sesión y volvé a entrar.

---

## Paso 5: elegir el dominio (gratis)

Caddy necesita un nombre que apunte a la IP para sacar el certificado HTTPS. Dos opciones:

### Opción A: DuckDNS (recomendada)

1. Entrá a <https://www.duckdns.org> y logueate con GitHub o Google.
2. Elegí un subdominio, por ejemplo `erikiosco`, y tocá **add domain**.
3. En **current ip**, poné la IP pública de la máquina y tocá **update ip**.
4. Verificá desde la máquina:
   ```bash
   getent hosts erikiosco.duckdns.org
   ```
   Tiene que devolver la IP pública.

### Opción B: sin crear cuenta (`sslip.io`)

Usá directamente `TU-IP.sslip.io`, por ejemplo `140.238.10.20.sslip.io`. No hay que registrar nada.
Es menos prolijo, pero funciona y el certificado es válido.

> En los dos casos, el dominio va en `.env` **sin** `https://` y **sin** barra final.
>
> Si querés que la IP no cambie nunca, reservala en **Networking → Reserved Public IPs** y asignala a la
> instancia. Es gratis mientras esté en uso.

---

## Paso 6: bajar el código en la máquina

El repositorio es privado, así que usá una **deploy key** de solo lectura:

```bash
ssh-keygen -t ed25519 -C "oracle-erikiosco" -f ~/.ssh/github_erikiosco -N ""
cat ~/.ssh/github_erikiosco.pub
```

1. Copiá la clave pública que muestra el comando.
2. En GitHub: repositorio → **Settings → Deploy keys → Add deploy key**.
3. Pegala, ponele un nombre (`oracle`) y **no** marques *Allow write access*.

Configurá SSH y cloná:

```bash
cat >> ~/.ssh/config <<'EOF'
Host github.com
  IdentityFile ~/.ssh/github_erikiosco
EOF
chmod 600 ~/.ssh/config

ssh -T git@github.com    # aceptá la huella con "yes"
git clone git@github.com:404909-Araujo/EriKiosco.git
cd EriKiosco
```

> Alternativa con token: `git clone https://TU_TOKEN@github.com/404909-Araujo/EriKiosco.git`.

---

## Paso 7: configurar las claves

```bash
cd despliegue/oracle
cp .env.example .env
chmod +x respaldar.sh restaurar.sh
```

Generá tres claves distintas:

```bash
openssl rand -base64 48
openssl rand -base64 48
openssl rand -base64 48
```

Editá el archivo:

```bash
nano .env
```

Completá:

| Variable | Qué poner |
|---|---|
| `DOMINIO` | `erikiosco.duckdns.org` o `TU-IP.sslip.io` |
| `POSTGRES_PASSWORD` | una de las claves generadas |
| `JWT_SECRET` | otra clave generada |
| `RECUPERACION_CLAVE` | otra clave generada |

Guardá con `Ctrl+O`, `Enter`, `Ctrl+X`.

> **Importante:** `RECUPERACION_CLAVE` es la clave maestra para recuperar el administrador si se olvida la
> contraseña. Guardala en un gestor de contraseñas, no solo en la máquina.

---

## Paso 8: levantar la app

```bash
docker compose up -d --build
```

La primera compilación tarda **10–20 minutos** (Angular + Maven). Seguí el arranque:

```bash
docker compose ps
docker compose logs -f app
```

Esperá:

```
Tomcat started on port 8080
Started EriKioscoApplication
```

Y en los logs de Caddy:

```bash
docker compose logs -f web
```

Esperá el mensaje de certificado obtenido (`certificate obtained successfully`). Después `Ctrl+C` para
salir de los logs (no apaga nada).

---

## Paso 9: primer uso

1. Abrí `https://TU-DOMINIO/estado`: tiene que responder:
   ```json
   {"estado":"ok","baseDeDatos":"ok", ...}
   ```
2. Abrí `https://TU-DOMINIO`: la base está vacía, así que pide **crear el administrador**.
3. Elegí un usuario y una contraseña nuevos y fuertes.
4. En **Mi cuenta**, configurá el nombre del kiosco y el ticket.
5. En **Usuarios**, creá los cajeros.
6. Probá una venta completa.

---

## Paso 10: respaldos automáticos

El respaldo de la base lo hace `respaldar.sh` con `pg_dump`:

```bash
./respaldar.sh
ls -lh backups/
```

Probá una vez a mano y después programalo todos los días a las 3:00:

```bash
crontab -e
```

Agregá esta línea (una sola):

```
0 3 * * * /home/ubuntu/EriKiosco/despliegue/oracle/respaldar.sh >> /home/ubuntu/EriKiosco/despliegue/oracle/backups/respaldo.log 2>&1
```

Se conservan **14 días**. Copiá uno de vez en cuando fuera de la máquina (a tu PC o a Drive):

```powershell
scp -i $HOME\.ssh\erikiosco ubuntu@IP_PUBLICA:~/EriKiosco/despliegue/oracle/backups/*.dump .
```

### Restaurar un respaldo

```bash
./restaurar.sh backups/erikiosco-AAAAMMDD-HHMM.dump
```

Pide escribir `RESTAURAR`, detiene la app, reemplaza los datos y la vuelve a levantar. **Reemplaza todo**:
usalo con cuidado.

---

## Actualizar la app

```bash
cd ~/EriKiosco
git pull
cd despliegue/oracle
./respaldar.sh
docker compose up -d --build
```

Flyway aplica las migraciones solo al arrancar. Antes de actualizar, hacé un respaldo.

---

## Seguridad y mantenimiento

- **SSH:** limitá el puerto 22 a tu IP en la Security List de Oracle.
- **Actualizaciones:** una vez por mes, `sudo apt update && sudo apt upgrade -y`. Podés activar
  `unattended-upgrades` para que se actualice solo.
- **Base de datos:** nunca abras el puerto 5432. Solo la app la ve por la red interna de Docker.
- **Claves:** `.env` no se sube a GitHub (ya está ignorado). Guardá una copia en un gestor de contraseñas.
- **Disco:** si se llena, `docker image prune -f` borra imágenes viejas.
- **Dominio:** si la IP pública cambia (por ejemplo, si recreás la instancia), actualizá DuckDNS.
- **Nunca uses `docker compose down -v`**: la `-v` borra los volúmenes, o sea, **la base de datos y los
  respaldos que estén solo ahí**. Para apagar sin borrar nada: `docker compose down`.

---

## Si algo falla

| Síntoma | Qué revisar |
|---|---|
| La página no carga | Security List de Oracle, reglas de `iptables` y `docker compose ps` |
| Error de certificado en Caddy | El dominio no apunta a la IP, o los puertos 80/443 no llegan a la máquina |
| **502 Bad Gateway** | La app no arrancó: `docker compose logs app` |
| `password authentication failed` | Cambiaste `POSTGRES_PASSWORD` después del primer arranque. Volvé al valor viejo o recreá el volumen (pierde datos) |
| La app no arranca y habla de la base | `DB_URL`, usuario o contraseña; revisá `docker compose logs base` |
| `permission denied` al usar docker | Cerrá sesión y volvé a entrar, o ejecutá `newgrp docker` |
| No puede clonar el repo | Deploy key mal cargada o sin acceso al repositorio |
| Se llenó el disco | `df -h` y `docker image prune -f` |
| La compilación se queda sin memoria (máquina de 6 GB) | Agregá 2 GB de swap (abajo) o usá 12 GB de RAM |

Si la máquina tiene 6 GB y la compilación falla por memoria, agregá swap:

```bash
sudo fallocate -l 2G /swapfile
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

Ver la app por dentro (sin pasar por Caddy):

```bash
docker compose exec app wget -qO- http://localhost:8080/estado
```

---

## Checklist final

- [ ] `https://TU-DOMINIO/estado` responde `"estado":"ok"`.
- [ ] Entra el administrador y se puede vender.
- [ ] `./respaldar.sh` genera un archivo en `backups/`.
- [ ] El cron diario está cargado (`crontab -l`).
- [ ] Se guardó una copia de `.env` fuera de la máquina.
- [ ] El puerto 22 está limitado a tu IP.
- [ ] El monitoreo externo apunta a `https://TU-DOMINIO/estado` (ver [MONITOREO.md](MONITOREO.md)).
