#!/bin/sh
# Copias de seguridad de PostgreSQL (formato custom de pg_dump, comprimido).
#   sh backup.sh          → bucle: una copia cada BACKUP_INTERVAL_HOURS (24 por defecto)
#   sh backup.sh once     → una sola copia y sale
# Conexión por las variables estándar PGHOST, PGUSER, PGPASSWORD, PGDATABASE.
# Se borran las copias de más de BACKUP_KEEP_DAYS días (14 por defecto).
set -eu

DIR="${BACKUP_DIR:-/backups}"
KEEP_DAYS="${BACKUP_KEEP_DAYS:-14}"
INTERVAL_HOURS="${BACKUP_INTERVAL_HOURS:-24}"

dump() {
  file="$DIR/spabila-$(date -u +%Y%m%dT%H%M%SZ).dump"
  # Se escribe en un fichero temporal y se renombra al final: nunca queda una copia a medias con nombre válido.
  pg_dump --format=custom --file="$file.tmp"
  # Comprobación mínima de integridad: pg_restore debe poder leer el índice del fichero.
  pg_restore --list "$file.tmp" > /dev/null
  mv "$file.tmp" "$file"
  echo "$(date -u +%FT%TZ) copia creada: $file ($(wc -c < "$file") bytes)"
  find "$DIR" -name 'spabila-*.dump' -mtime +"$KEEP_DAYS" -print -delete | sed 's/^/  borrada por antigua: /'
}

mkdir -p "$DIR"
if [ "${1:-}" = "once" ]; then
  dump
  exit 0
fi

while true; do
  # Un fallo puntual (p. ej. la BD reiniciándose) no debe parar el servicio: se reintenta en el siguiente ciclo.
  dump || echo "$(date -u +%FT%TZ) ERROR: la copia ha fallado" >&2
  sleep "$((INTERVAL_HOURS * 3600))"
done
