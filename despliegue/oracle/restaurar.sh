#!/usr/bin/env bash
# Restaura un respaldo hecho con respaldar.sh.
# ATENCIÓN: reemplaza TODOS los datos actuales por los del respaldo.
set -euo pipefail

cd "$(dirname "$0")"

if [ $# -ne 1 ] || [ ! -f "$1" ]; then
    echo "Uso: ./restaurar.sh backups/erikiosco-AAAAMMDD-HHMM.dump" >&2
    exit 1
fi

ARCHIVO="$1"

echo "ATENCIÓN: esto reemplaza TODOS los datos actuales por los del respaldo:"
echo "  $ARCHIVO"
read -r -p "Escribí RESTAURAR para continuar: " confirmacion
if [ "$confirmacion" != "RESTAURAR" ]; then
    echo "Cancelado."
    exit 1
fi

# La app se detiene para que no escriba mientras se reemplazan las tablas.
docker compose stop app

# Si la restauración falla, la app se vuelve a levantar igual (con los datos que haya quedado).
trap 'docker compose start app' EXIT

docker compose exec -T base sh -c \
    'pg_restore --clean --if-exists --no-owner --no-privileges --single-transaction --exit-on-error -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
    < "$ARCHIVO"

echo "Restauración terminada."
echo "Revisá https://TU-DOMINIO/estado y probá una venta."
