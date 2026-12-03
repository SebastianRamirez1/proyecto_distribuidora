#!/usr/bin/env bash
# Despliega la última versión de main.  Uso (en el servidor):  deploy/actualizar.sh
set -euo pipefail
DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
COMPOSE=(docker compose -f "$DEPLOY_DIR/docker-compose.yml" --env-file "$DEPLOY_DIR/.env")
set -a; . "$DEPLOY_DIR/.env"; set +a

cd "$DEPLOY_DIR/.."
echo "== Código"
git pull --ff-only
git log --oneline -1

echo "== Imágenes (parches de seguridad de PostgreSQL, Caddy y las bases de la app)"
"${COMPOSE[@]}" pull db caddy
"${COMPOSE[@]}" build --pull app

echo "== Arranque"
"${COMPOSE[@]}" up -d

echo "== Esperando a que la app esté sana (hasta 5 min)"
for _ in $(seq 1 60); do
  estado="$(docker inspect --format '{{.State.Health.Status}}' "$("${COMPOSE[@]}" ps -q app)" 2>/dev/null || echo desconocido)"
  if [ "$estado" = "healthy" ]; then
    docker image prune -f >/dev/null
    echo "✅ Desplegado: https://$DOMINIO"
    exit 0
  fi
  sleep 5
done
echo "❌ La app no quedó sana. Revisa:  docker compose -f deploy/docker-compose.yml logs --tail=100 app" >&2
exit 1
