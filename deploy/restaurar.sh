#!/usr/bin/env bash
# Restaura una copia cifrada. REEMPLAZA todos los datos actuales de la base.
# Antes de restaurar hace una copia del estado actual (por si te equivocas de archivo).
# Uso:  deploy/restaurar.sh <copia.dump.age> <clave-privada-age.txt>
set -euo pipefail
[ $# -eq 2 ] || { echo "Uso: $0 <copia.dump.age> <clave-privada-age.txt>" >&2; exit 1; }
COPIA="$1"
CLAVE="$2"
[ -s "$COPIA" ] || { echo "No existe la copia $COPIA" >&2; exit 1; }
[ -s "$CLAVE" ] || { echo "No existe la clave $CLAVE" >&2; exit 1; }

DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
set -a; . "$DEPLOY_DIR/.env"; set +a
COMPOSE=(docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env")

# Comprueba que la clave abre la copia antes de tocar nada
# (|| true: al cortar con head, age recibe SIGPIPE y con pipefail eso no es un error)
cabecera="$(age --decrypt --identity "$CLAVE" "$COPIA" 2>/dev/null | head -c 5 || true)"
[ "$cabecera" = "PGDMP" ] || { echo "La clave no abre esa copia (o el archivo no es una copia válida)" >&2; exit 1; }

echo "Vas a REEMPLAZAR todos los datos actuales por los de: $COPIA"
read -r -p "Escribe RESTAURAR para continuar: " confirmacion
[ "$confirmacion" = "RESTAURAR" ] || { echo "Cancelado."; exit 1; }

echo "== Copia de seguridad del estado actual"
"$DEPLOY_DIR/backup.sh"

echo "== Restaurando"
"${COMPOSE[@]}" stop app
age --decrypt --identity "$CLAVE" "$COPIA" \
  | "${COMPOSE[@]}" exec -T db pg_restore -U "$DB_USERNAME" -d "${DB_NAME:-distribuidora}" \
      --clean --if-exists --no-owner --no-acl
"${COMPOSE[@]}" start app
echo "✅ Restaurado. La app vuelve a arrancar en uno o dos minutos."
