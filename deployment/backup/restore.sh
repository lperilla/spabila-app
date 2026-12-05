#!/bin/sh
# Restaura una copia en una base de datos NUEVA y comprueba que quedó bien.
#   sh restore.sh FICHERO.dump [BASE_DESTINO]
# La base destino por defecto es "spabila_restore": no toca la base en uso. Si existe, se recrea.
# Para sustituir la base real hay que parar el backend y confirmarlo:
#   CONFIRM_OVERWRITE=yes sh restore.sh FICHERO.dump spabila
# Conexión por las variables estándar PGHOST, PGUSER, PGPASSWORD (y PGDATABASE = base de mantenimiento, "postgres").
set -eu

FILE="${1:?uso: restore.sh FICHERO.dump [BASE_DESTINO]}"
TARGET="${2:-spabila_restore}"
ADMIN_DB="${RESTORE_ADMIN_DB:-postgres}"

[ -s "$FILE" ] || { echo "No existe o está vacío: $FILE" >&2; exit 1; }
if [ "$TARGET" = "${SPABILA_LIVE_DB:-spabila}" ] && [ "${CONFIRM_OVERWRITE:-}" != "yes" ]; then
  echo "Rechazado: $TARGET es la base en uso. Para sobrescribirla (con el backend parado) usa CONFIRM_OVERWRITE=yes." >&2
  exit 1
fi

psql -v ON_ERROR_STOP=1 -d "$ADMIN_DB" -q -c "DROP DATABASE IF EXISTS \"$TARGET\" WITH (FORCE)" -c "CREATE DATABASE \"$TARGET\""
pg_restore --exit-on-error --no-owner -d "$TARGET" "$FILE"

echo "Restaurada en la base \"$TARGET\". Comprobación:"
psql -d "$TARGET" -At -F ' = ' -c "
  select 'app_user', count(*) from app_user union all
  select 'location', count(*) from location union all
  select 'space', count(*) from space union all
  select 'booking', count(*) from booking order by 1"
if psql -d "$TARGET" -Atc "select 1 from pg_constraint where conname = 'booking_no_overlap'" | grep -q 1; then
  echo "restricción booking_no_overlap = presente"
else
  echo "ERROR: falta la restricción booking_no_overlap" >&2
  exit 1
fi
