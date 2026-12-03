# Despliegue en Oracle Cloud (Always Free)

Guía paso a paso para poner la app en un servidor propio, gratis, con HTTPS y copias
de seguridad cifradas. Los pasos marcados con 🖱️ se hacen en la consola web de Oracle;
los marcados con 💻 en una terminal.

```
Internet ──443──► Caddy (HTTPS) ──► app (Spring Boot + React) ──► PostgreSQL
                  único puerto público     red interna de Docker, sin puertos abiertos
```

| Archivo | Qué hace |
|---------|----------|
| `Dockerfile` | Imagen de producción: compila frontend y backend y deja solo el JRE, sin root |
| `docker-compose.yml` | PostgreSQL + app + Caddy. Solo Caddy expone puertos |
| `Caddyfile` | HTTPS automático (Let's Encrypt) y proxy hacia la app |
| `preparar-servidor.sh` | Una vez: Docker, firewall, SSH solo con llave, fail2ban, actualizaciones automáticas y copia diaria |
| `generar-env.sh` | Crea `deploy/.env` con secretos aleatorios nuevos y la clave de las copias |
| `backup.sh` | Copia cifrada de la base (la ejecuta un timer cada día a las 3:00 a. m.) |
| `restaurar.sh` | Restaura una copia (antes guarda el estado actual) |
| `actualizar.sh` | Despliega la última versión de `main` |

> 🔒 **Nunca** subas a git `deploy/.env`, las copias (`*.dump.age`) ni las claves privadas.
> El repositorio es público. `.gitignore` ya los excluye.

---

## 1. Cuenta de Oracle 🖱️

1. Pasa la cuenta a **Pay As You Go** (Billing → Upgrade). Sigue siendo gratis mientras uses
   solo recursos *Always Free*, y evita que Oracle **recupere la máquina** por estar
   "inactiva" (una app pequeña usa muy poca CPU y en cuentas gratuitas eso pasa).
2. Crea una **alerta de presupuesto** de 1 USD (Billing → Budgets) para enterarte al instante
   si algo empieza a cobrar.
3. Cuando crees recursos, fíjate que digan **Always Free-eligible**.

## 2. Crear el servidor 🖱️

Compute → Instances → **Create instance**:

- **Image:** Canonical Ubuntu 24.04.
- **Shape:** Ampere → `VM.Standard.A1.Flex` con **2 OCPU y 12 GB** (el límite gratis es
  4 OCPU / 24 GB en total; así te queda margen).
- **Networking:** VCN nueva con subred **pública** y *Assign a public IPv4 address*.
- **SSH keys:** *Generate a key pair* y **descarga la clave privada**. Guárdala bien: es la
  única forma de entrar.
- **Boot volume:** 50 GB es suficiente (el límite gratis es 200 GB en total).

Si sale *Out of capacity*, prueba otro *Availability Domain* o vuelve a intentarlo más tarde.

Anota la **IP pública** de la instancia.

## 3. Abrir HTTP y HTTPS en la red de Oracle 🖱️

Instance → Subnet → Security List → **Add Ingress Rules**:

| Source CIDR | Protocolo | Puerto |
|-------------|-----------|--------|
| `0.0.0.0/0` | TCP | 80 |
| `0.0.0.0/0` | TCP | 443 |
| `0.0.0.0/0` | UDP | 443 (opcional, HTTP/3) |

El puerto 22 (SSH) ya viene abierto. PostgreSQL y la app **no** se abren nunca.

## 4. Dominio

Let's Encrypt necesita un nombre, no una IP. Opción gratis:
[DuckDNS](https://www.duckdns.org): entra, crea un subdominio (p. ej. `mi-distribuidora`)
y pon la IP pública del paso 2. Si compras un dominio propio, crea un registro **A** hacia
esa IP.

## 5. Preparar el servidor 💻

Desde tu PC (PowerShell o terminal):

```bash
ssh -i ruta/a/tu-clave.key ubuntu@IP_DEL_SERVIDOR
```

Ya dentro del servidor:

```bash
git clone https://github.com/SebastianRamirez1/proyecto_distribuidora.git
cd proyecto_distribuidora
sudo bash deploy/preparar-servidor.sh
exit
```

Vuelve a entrar por SSH (para que tu usuario pueda usar Docker).

## 6. Configuración y secretos 💻

```bash
cd proyecto_distribuidora
bash deploy/generar-env.sh
```

Te pide el dominio y un usuario para la app (no `admin`). Genera contraseña, secreto JWT,
contraseña de la base y la clave de cifrado de las copias.

1. **Guarda la contraseña de la app** que muestra en tu gestor de contraseñas.
2. **Saca la clave privada de las copias del servidor.** Desde tu PC:
   ```bash
   scp -i ruta/a/tu-clave.key ubuntu@IP_DEL_SERVIDOR:clave-copias-age.txt .
   ```
   Guárdala en un lugar seguro (gestor de contraseñas o una USB) y, en el servidor:
   ```bash
   shred -u ~/clave-copias-age.txt
   ```
   El servidor solo conserva la clave **pública**: puede cifrar copias pero no abrirlas.
   Si alguien entra al servidor o al almacenamiento de las copias, no puede leerlas.

## 7. Arrancar 💻

```bash
docker compose -f deploy/docker-compose.yml up -d --build
```

El primer build tarda unos minutos. Comprueba:

```bash
docker compose -f deploy/docker-compose.yml ps      # los 3 servicios "running", app "healthy"
curl https://TU-DOMINIO/api/health                   # → OK
```

Abre `https://TU-DOMINIO` en el navegador y entra con el usuario y la contraseña del paso 6.

## 8. Copias fuera del servidor 💻

Las copias diarias quedan en `/var/backups/distribuidora` (30 días). **Tienen que estar
también fuera del servidor**: si Oracle suspende la cuenta o el disco falla, son lo único
que queda. Configura al menos un destino con `rclone config`:

**A. Object Storage de Oracle** (gratis hasta 20 GB):
1. 🖱️ Storage → Buckets → **Create bucket** (visibilidad *Private*), p. ej. `distribuidora-copias`.
2. 🖱️ Perfil → *Customer secret keys* → **Generate secret key** (copia la clave secreta,
   solo se muestra una vez).
3. 💻 `rclone config` → nuevo remoto `oci`, tipo `s3`, provider `Other`, con la access key y
   la secret key del paso anterior, y como endpoint
   `https://<namespace>.compat.objectstorage.<region>.oraclecloud.com`
   (el *namespace* sale en Tenancy details; la región, p. ej. `sa-bogota-1`).

**B. Google Drive:** `rclone config` → nuevo remoto `gdrive`, tipo `drive`. Como el servidor
no tiene navegador, rclone te pedirá ejecutar `rclone authorize "drive"` en tu PC.

Luego edita `deploy/.env`:

```bash
RCLONE_REMOTES="oci:distribuidora-copias gdrive:distribuidora-copias"
```

y prueba:

```bash
deploy/backup.sh          # debe decir "Copia creada" y "Subida a ..."
```

Opcional: crea un check gratis en [healthchecks.io](https://healthchecks.io), pon su URL en
`BACKUP_PING_URL` y te avisará por correo el día que una copia no llegue.

## 9. Probar la restauración (antes de meter datos reales) 💻

Una copia que nunca se ha restaurado no es una copia. Con la base de prueba:

1. Crea un cliente de prueba en la app y ejecuta `deploy/backup.sh`.
2. Borra o cambia ese cliente.
3. Sube temporalmente la clave privada y restaura:
   ```bash
   # desde tu PC
   scp -i ruta/a/tu-clave.key clave-copias-age.txt ubuntu@IP_DEL_SERVIDOR:
   # en el servidor
   deploy/restaurar.sh /var/backups/distribuidora/distribuidora_AAAAMMDD_HHMMSS.dump.age ~/clave-copias-age.txt
   shred -u ~/clave-copias-age.txt
   ```
4. Comprueba que el cliente volvió. Luego borra los datos de prueba y empieza con los reales.

## 10. Actualizar a una nueva versión 💻

Después de mergear un PR a `main`:

```bash
cd proyecto_distribuidora && deploy/actualizar.sh
```

Baja el código, reconstruye con las imágenes base al día, reinicia y espera a que la app
esté sana.

## Mantenimiento

| Para | Comando |
|------|---------|
| Ver logs de la app | `docker compose -f deploy/docker-compose.yml logs --tail=100 app` |
| Ver cuándo toca la próxima copia | `systemctl list-timers distribuidora-backup.timer` |
| Ver el resultado de la última copia | `journalctl -u distribuidora-backup --since today` |
| Espacio en disco | `df -h /` |
| Reiniciar todo | `docker compose -f deploy/docker-compose.yml restart` |

El sistema instala solo los parches de seguridad de Ubuntu (`unattended-upgrades`).
Si un parche pide reinicio, haz `sudo reboot` en un momento sin ventas: los contenedores
vuelven a arrancar solos.

### Si se pierde el servidor

Crea otro servidor (pasos 2 a 7) con el **mismo** `deploy/.env` si lo tienes guardado (si no,
genera uno nuevo), descarga la última copia del bucket o de Drive y restaúrala con el paso 9.
