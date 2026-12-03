#!/usr/bin/env bash
# Copia cifrada de la base de datos. La ejecuta cada día el timer distribuidora-backup
# (ver preparar-servidor.sh); también se puede lanzar a mano:  deploy/backup.sh
set -euo pipefail
DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
set -a; . "$DEPLOY_DIR/.env"; set +a
COMPOSE=(docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env")

: "${BACKUP_AGE_RECIPIENT:?Falta BACKUP_AGE_RECIPIENT en deploy/.env}"
DIR="${BACKUP_DIR:-/var/backups/distribuidora}"
DIAS="${BACKUP_DIAS:-30}"

umask 077
mkdir -p "$DIR"
ARCHIVO="$DIR/distribuidora_$(date +%Y%m%d_%H%M%S).dump.age"
PARCIAL="$ARCHIVO.parcial"
trap 'rm -f "$PARCIAL"' EXIT

# pg_dump → age: el volcado nunca se escribe sin cifrar en el disco
"${COMPOSE[@]}" exec -T db pg_dump -U "$DB_USERNAME" -d "${DB_NAME:-distribuidora}" \
  --format=custom --no-owner --no-acl \
  | age --encrypt --recipient "$BACKUP_AGE_RECIPIENT" > "$PARCIAL"
[ -s "$PARCIAL" ] || { echo "ERROR: la copia salió vacía" >&2; exit 1; }
mv "$PARCIAL" "$ARCHIVO"
echo "Copia creada: $ARCHIVO ($(du -h "$ARCHIVO" | cut -f1))"

find "$DIR" -name 'distribuidora_*.dump.age' -mtime +"$DIAS" -delete

fallos=0
if [ -z "${RCLONE_REMOTES:-}" ]; then
  echo "AVISO: RCLONE_REMOTES está vacío; la copia solo existe en este servidor." >&2
fi
for destino in ${RCLONE_REMOTES:-}; do
  if rclone copy "$ARCHIVO" "$destino"; then
    echo "Subida a $destino"
  else
    echo "ERROR: no se pudo subir a $destino" >&2
    fallos=1
  fi
done
[ "$fallos" -eq 0 ] || exit 1

if [ -n "${BACKUP_PING_URL:-}" ]; then
  curl -fsS -m 10 --retry 3 "$BACKUP_PING_URL" >/dev/null || echo "AVISO: no se pudo avisar a BACKUP_PING_URL" >&2
fi
