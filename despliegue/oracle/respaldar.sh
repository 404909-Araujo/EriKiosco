#!/usr/bin/env bash
# Respaldo completo de la base de EriKiosco (formato pg_dump).
# Se puede ejecutar a mano o desde cron (ver docs/ORACLE.md).
set -euo pipefail

cd "$(dirname "$0")"

CARPETA="backups"
DIAS_A_CONSERVAR=14
mkdir -p "$CARPETA"

ARCHIVO="$CARPETA/erikiosco-$(date +%Y%m%d-%H%M).dump"

# Las variables POSTGRES_USER y POSTGRES_DB las tiene el contenedor de la base.
docker compose exec -T base sh -c 'pg_dump -Fc -U "$POSTGRES_USER" -d "$POSTGRES_DB"' > "$ARCHIVO"

if [ ! -s "$ARCHIVO" ]; then
    rm -f "$ARCHIVO"
    echo "ERROR: el respaldo salió vacío." >&2
    exit 1
fi

# Borra los respaldos más viejos que DIAS_A_CONSERVAR.
find "$CARPETA" -name 'erikiosco-*.dump' -mtime +"$DIAS_A_CONSERVAR" -delete

echo "Respaldo listo: $ARCHIVO ($(du -h "$ARCHIVO" | cut -f1))"
