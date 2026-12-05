#!/usr/bin/env bash
# Crea deploy/.env con secretos aleatorios NUEVOS y la clave de cifrado de las copias.
# Uso (en el servidor, desde la raíz del repo):  bash deploy/generar-env.sh
set -euo pipefail
DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
ENV_FILE="$DEPLOY_DIR/.env"
CLAVE_PRIVADA="$HOME/clave-copias-age.txt"

if [ -e "$ENV_FILE" ]; then
  echo "deploy/.env ya existe: no lo sobrescribo. Bórralo a mano si de verdad quieres regenerarlo." >&2
  exit 1
fi
command -v age-keygen >/dev/null || { echo "Falta age: ejecuta antes deploy/preparar-servidor.sh" >&2; exit 1; }

read -r -p "Dominio de la app (ej. mi-distribuidora.duckdns.org): " DOMINIO
[[ "$DOMINIO" =~ ^[A-Za-z0-9.-]+\.[A-Za-z]{2,}$ ]] || { echo "Dominio inválido" >&2; exit 1; }
read -r -p "Usuario para entrar a la app (no uses 'admin'): " APP_USERNAME
[[ "$APP_USERNAME" =~ ^[A-Za-z0-9._-]{4,40}$ ]] || { echo "Usuario inválido (4-40 letras, números, . _ -)" >&2; exit 1; }
[ "${APP_USERNAME,,}" != "admin" ] || { echo "Elige un usuario distinto de admin" >&2; exit 1; }

APP_PASSWORD="$(openssl rand -base64 24 | tr -d '/+=\n' | cut -c1-24)"
DB_PASSWORD="$(openssl rand -hex 24)"
JWT_SECRET="$(openssl rand -hex 64)"
# Límite de memoria de la app según la RAM del servidor (1 GB → 512m; más → 2g)
ram_kb="$(awk '/MemTotal/ {print $2}' /proc/meminfo)"
if [ "$ram_kb" -lt 2000000 ]; then APP_MEMORIA=512m; else APP_MEMORIA=2g; fi

if [ ! -e "$CLAVE_PRIVADA" ]; then
  (umask 077 && age-keygen -o "$CLAVE_PRIVADA" 2>/dev/null)
fi
BACKUP_AGE_RECIPIENT="$(age-keygen -y "$CLAVE_PRIVADA")"

umask 077
cat > "$ENV_FILE" <<CONF
DOMINIO=$DOMINIO
DB_NAME=distribuidora
DB_USERNAME=distribuidora
DB_PASSWORD=$DB_PASSWORD
APP_USERNAME=$APP_USERNAME
APP_PASSWORD=$APP_PASSWORD
JWT_SECRET=$JWT_SECRET
APP_MEMORIA=$APP_MEMORIA
BACKUP_AGE_RECIPIENT=$BACKUP_AGE_RECIPIENT
BACKUP_DIR=/var/backups/distribuidora
BACKUP_DIAS=30
RCLONE_REMOTES=
BACKUP_PING_URL=
CONF

cat <<MSG

✅ Creado deploy/.env (solo lo puede leer tu usuario).

  Usuario de la app:    $APP_USERNAME
  Contraseña de la app: $APP_PASSWORD

  👉 Guarda esa contraseña AHORA en tu gestor de contraseñas: no se vuelve a mostrar
     (está en deploy/.env si la necesitas).

  👉 La clave PRIVADA para abrir las copias está en: $CLAVE_PRIVADA
     Descárgala a tu PC (ver deploy/README.md, paso 6), guárdala en un lugar seguro
     y luego bórrala del servidor con:  shred -u $CLAVE_PRIVADA
     Sin esa clave las copias NO se pueden restaurar.
MSG
