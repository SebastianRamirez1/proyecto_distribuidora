#!/usr/bin/env bash
# Prepara un Ubuntu 22.04/24.04 recién creado en Oracle Cloud (ARM o x86). Se ejecuta una vez:
#   sudo bash deploy/preparar-servidor.sh
# Es idempotente: se puede volver a ejecutar sin romper nada.
set -euo pipefail
[ "$(id -u)" -eq 0 ] || { echo "Ejecútalo con sudo" >&2; exit 1; }
USUARIO="${SUDO_USER:-ubuntu}"
DEPLOY_DIR="$(cd "$(dirname "$0")" && pwd)"
export DEBIAN_FRONTEND=noninteractive

echo "== 1/6 Sistema al día y zona horaria de Colombia"
apt-get update -q
apt-get upgrade -y -q
timedatectl set-timezone America/Bogota

echo "== 2/6 Herramientas: git, age (cifrado), rclone (subir copias), fail2ban, actualizaciones automáticas"
apt-get install -y -q ca-certificates curl git openssl age rclone fail2ban unattended-upgrades iptables-persistent
dpkg-reconfigure -f noninteractive unattended-upgrades

echo "== 3/6 Docker (repositorio oficial de Docker)"
if ! command -v docker >/dev/null; then
  install -m 0755 -d /etc/apt/keyrings
  curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
  chmod a+r /etc/apt/keyrings/docker.asc
  echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
    > /etc/apt/sources.list.d/docker.list
  apt-get update -q
  apt-get install -y -q docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
fi
usermod -aG docker "$USUARIO"
systemctl enable --now docker

echo "== 4/6 Firewall del servidor: abrir 80 y 443 (además de la Security List de Oracle)"
for regla in "-p tcp --dport 80" "-p tcp --dport 443" "-p udp --dport 443"; do
  # shellcheck disable=SC2086
  iptables -C INPUT $regla -j ACCEPT 2>/dev/null || iptables -I INPUT 1 $regla -j ACCEPT
done
netfilter-persistent save

echo "== 5/6 SSH solo con llave, sin root"
cat > /etc/ssh/sshd_config.d/99-distribuidora.conf <<CONF
PasswordAuthentication no
KbdInteractiveAuthentication no
PermitRootLogin no
CONF
sshd -t && systemctl reload ssh

echo "== 6/6 Copias diarias (3:00 a. m.) con systemd"
install -d -m 700 -o "$USUARIO" -g "$USUARIO" /var/backups/distribuidora
cat > /etc/systemd/system/distribuidora-backup.service <<CONF
[Unit]
Description=Copia cifrada de la base de datos de la distribuidora
After=docker.service
Requires=docker.service

[Service]
Type=oneshot
User=$USUARIO
ExecStart=$DEPLOY_DIR/backup.sh
CONF
cat > /etc/systemd/system/distribuidora-backup.timer <<CONF
[Unit]
Description=Copia diaria de la base de datos de la distribuidora

[Timer]
OnCalendar=*-*-* 03:00:00
RandomizedDelaySec=10min
Persistent=true

[Install]
WantedBy=timers.target
CONF
systemctl daemon-reload
systemctl enable --now distribuidora-backup.timer

echo
echo "✅ Servidor listo. Cierra la sesión SSH y vuelve a entrar para que tu usuario use Docker."
echo "   Siguiente paso: bash deploy/generar-env.sh"
