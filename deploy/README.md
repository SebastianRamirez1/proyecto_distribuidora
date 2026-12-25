# Despliegue en un servidor propio (capa gratuita de Oracle Cloud o Google Cloud)

Guía paso a paso para poner la app en un servidor propio, gratis, con HTTPS y copias
de seguridad cifradas. Los pasos marcados con 🖱️ se hacen en la consola web del proveedor;
los marcados con 💻 en una terminal.

Dos opciones gratuitas permanentes:

| | Oracle Cloud (A1.Flex) | Google Cloud (e2-micro) |
|---|---|---|
| Memoria | 4 GB (hasta 12 GB gratis) | 1 GB (+ 2 GB de swap que crea `preparar-servidor.sh`) |
| Regiones | La de tu cuenta | Solo Estados Unidos (`us-west1`, `us-central1`, `us-east1`) |
| Disponibilidad | A menudo sin espacio; Oracle la sigue pidiendo solo | Inmediata |
| Pasos | 1 y 2 (3 solo si la creas a mano) | 2-G y 3-G |

Desde el paso 4 todo es igual en los dos.

```
Internet ──443──► Caddy (HTTPS) ──► app (Spring Boot + React) ──► PostgreSQL
                  único puerto público     red interna de Docker, sin puertos abiertos
```

| Archivo | Qué hace |
|---------|----------|
| `Dockerfile` | Imagen de producción: compila frontend y backend y deja solo el JRE, sin root |
| `docker-compose.yml` | PostgreSQL + app + Caddy. Solo Caddy expone puertos |
| `Caddyfile` | HTTPS automático (Let's Encrypt) y proxy hacia la app |
| `oracle-pedir-servidor.sh` | En Cloud Shell de Oracle: pide la máquina gratuita y la sigue pidiendo mientras no haya espacio |
| `preparar-servidor.sh` | Una vez: Docker, firewall, SSH solo con llave, fail2ban, actualizaciones automáticas y copia diaria |
| `generar-env.sh` | Crea `deploy/.env` con secretos aleatorios nuevos y la clave de las copias |
| `backup.sh` | Copia cifrada de la base (la ejecuta un timer cada día a las 3:00 a. m.) |
| `restaurar.sh` | Restaura una copia (antes guarda el estado actual) |
| `actualizar.sh` | Despliega la última versión de `main` |

> 🔒 **Nunca** subas a git `deploy/.env`, las copias (`*.dump.age`) ni las claves privadas.
> El repositorio es público. `.gitignore` ya los excluye.

---

## 1. Cuenta de Oracle 🖱️

1. Con la **cuenta gratuita** basta; no hace falta pasarla a *Pay As You Go*. Ten en cuenta:
   - Las máquinas ARM gratuitas suelen estar agotadas. El paso 2 lo resuelve.
   - Oracle puede **recuperar una máquina gratuita inactiva**: la que durante 7 días usa menos
     del 20 % de CPU (percentil 95), de red y, en las ARM, de memoria. Por eso se piden 4 GB y
     no el máximo: con menos memoria total, la app ocupa un porcentaje mayor.
2. Si algún día la pasas a *Pay As You Go* (Billing → Upgrade), crea antes una **alerta de
   presupuesto** de 1 USD (Billing → Budgets) para enterarte al instante si algo empieza a cobrar.
3. Cuando crees recursos, fíjate que digan **Always Free-eligible**.

## 2. Crear el servidor 🖱️

Primero crea en tu PC una llave SSH propia (no la subas nunca a ningún sitio salvo la `.pub`):

```bash
ssh-keygen -t ed25519 -C deploy -f ~/.ssh/distribuidora
```

### A. Que Oracle la pida por ti (recomendado)

1. En la consola de Oracle abre **Cloud Shell** (icono `>_`, arriba a la derecha). Ya entra con
   tu sesión, así que no hay que crear claves de API.
2. Baja el script y pide la máquina con el contenido de `~/.ssh/distribuidora.pub`:
   ```bash
   curl -fsSLO https://raw.githubusercontent.com/SebastianRamirez1/proyecto_distribuidora/main/deploy/oracle-pedir-servidor.sh
   bash oracle-pedir-servidor.sh pedir "ssh-ed25519 AAAA... deploy"
   ```
   Crea la red, abre los puertos 22, 80 y 443, y deja a Oracle pidiendo una máquina de
   1 OCPU / 4 GB. Ya puedes cerrar la página y apagar el PC: Oracle repite la petición por su
   cuenta, cada vez con más espera entre intentos. Puede tardar horas o días.
3. Vuelve cuando quieras a ver si ya está:
   ```bash
   bash oracle-pedir-servidor.sh estado
   ```
4. Cuando la haya, anota la **IP pública** que muestra y sepárala del grupo:
   ```bash
   bash oracle-pedir-servidor.sh soltar
   ```
   Sigue en el paso 4.

> ⚠️ Hasta que la sueltes, la máquina pertenece a un grupo (*instance pool*). **No borres ese
> grupo a mano**: Oracle borraría también la máquina con todo lo que tenga.

### B. A mano

Compute → Instances → **Create instance**:

- **Image:** Canonical Ubuntu 24.04.
- **Shape:** Ampere → `VM.Standard.A1.Flex`, 1 OCPU / 4 GB (el límite gratis es 2 OCPU / 12 GB
  en total). Si tu región ofrece la AMD gratuita (`VM.Standard.E2.1.Micro`, 1 GB), también sirve;
  no está en todas: en Bogotá, por ejemplo, no existe.
- **Networking:** VCN nueva con subred **pública**. Si el asistente deja la IPv4 pública en
  "No", asígnala después en la VNIC de la instancia (*Ephemeral public IP*).
- **SSH keys:** *Paste public key* con el contenido de `~/.ssh/distribuidora.pub`.
- **Boot volume:** el tamaño por defecto (~47 GB) basta (el límite gratis es 200 GB en total).

Si sale *Out of capacity* (capacidad insuficiente), no se crea nada: usa la opción A para no
tener que repetirlo a mano.

Anota la **IP pública** de la instancia.

## 3. Abrir HTTP y HTTPS en la red de Oracle 🖱️

Solo si creaste el servidor a mano: el script del paso 2 ya los abre.

Instance → Subnet → Security List → **Add Ingress Rules**:

| Source CIDR | Protocolo | Puerto |
|-------------|-----------|--------|
| `0.0.0.0/0` | TCP | 80 |
| `0.0.0.0/0` | TCP | 443 |
| `0.0.0.0/0` | UDP | 443 (opcional, HTTP/3) |

El puerto 22 (SSH) ya viene abierto. PostgreSQL y la app **no** se abren nunca.

## 2-G. Alternativa: crear el servidor en Google Cloud 🖱️

1. En [console.cloud.google.com](https://console.cloud.google.com) crea un proyecto y activa
   la facturación (la tarjeta solo verifica la cuenta; la e2-micro entra en la capa gratuita).
   Crea una **alerta de presupuesto** de 1 USD (Facturación → Presupuestos y alertas).
2. Compute Engine → Instancias de VM → **Crear instancia**:
   - **Región:** `us-central1`, `us-east1` o `us-west1` (solo ahí es gratis).
   - **Tipo de máquina:** `e2-micro`.
   - **Disco de arranque:** Ubuntu 24.04 LTS (x86/64), tipo **Disco persistente estándar**,
     30 GB (los discos *balanceados* o *SSD* sí cobran).
   - **Firewall:** marca *Permitir tráfico HTTP* y *Permitir tráfico HTTPS*.
   - **Seguridad → Administrar acceso → Agregar elemento:** pega el contenido de
     `~/.ssh/distribuidora.pub`. La última palabra de la llave (`deploy`) será el usuario.
3. Anota la **IP externa**. Es efímera: no cambia mientras no detengas la máquina; si la
   detienes y cambia, actualízala en DuckDNS (paso 4). No reserves una IP estática: una IP
   reservada sin usar sí cobra.

> La capa gratuita incluye 1 GB al mes de salida a internet: de sobra para esta app, pero
> evita descargar copias grandes del servidor muchas veces.

## 3-G. Entrar

Con Google Cloud el usuario SSH es el de la llave (`deploy`), no `ubuntu`: en los comandos
siguientes cambia `ubuntu@` por `deploy@`.

## 4. Dominio

Let's Encrypt necesita un nombre, no una IP. Opción gratis:
[DuckDNS](https://www.duckdns.org): entra, crea un subdominio (p. ej. `mi-distribuidora`)
y pon la IP pública del paso 2. Si compras un dominio propio, crea un registro **A** hacia
esa IP.

## 5. Preparar el servidor 💻

Desde tu PC (PowerShell o terminal):

```bash
ssh -i ~/.ssh/distribuidora ubuntu@IP_DEL_SERVIDOR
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
contraseña de la base y la clave de cifrado de las copias, y ajusta `APP_MEMORIA` a la RAM
del servidor (512m con 1 GB).

1. **Guarda la contraseña de la app** que muestra en tu gestor de contraseñas.
2. **Saca la clave privada de las copias del servidor.** Desde tu PC:
   ```bash
   scp -i ~/.ssh/distribuidora ubuntu@IP_DEL_SERVIDOR:clave-copias-age.txt .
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

El primer build tarda unos minutos (en una e2-micro, 15 o más: compila con ayuda del swap). Comprueba:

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
   scp -i ~/.ssh/distribuidora clave-copias-age.txt ubuntu@IP_DEL_SERVIDOR:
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
