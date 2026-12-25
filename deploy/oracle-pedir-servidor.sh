#!/usr/bin/env bash
# Pide a Oracle una máquina ARM gratuita (Always Free: 1 OCPU / 4 GB) y, si no hay espacio
# ("Out of host capacity"), deja que Oracle la siga pidiendo solo, sin tu PC encendido.
# Se ejecuta en Cloud Shell (icono >_ de la consola de Oracle), que ya entra con tu sesión:
#   bash oracle-pedir-servidor.sh pedir "ssh-ed25519 AAAA... deploy"   # o la ruta de la .pub
#   bash oracle-pedir-servidor.sh estado     # ¿ya hay máquina? ¿con qué IP?
#   bash oracle-pedir-servidor.sh soltar     # con la máquina creada: deja de pedir y la separa
# Se puede repetir: reutiliza lo que ya exista. Nunca borra una máquina.
set -euo pipefail
export T="${OCI_TENANCY:?Ejecútalo en Cloud Shell, el icono >_ de la consola de Oracle}"
export N=distribuidora
TRABAJO="$(mktemp -d)"
trap 'rm -rf "$TRABAJO"' EXIT

# Primer id que devuelve una consulta de oci, o nada si no hay. Si la consulta falla, se detiene:
# confundir "no responde" con "no existe" crearía las cosas dos veces
primero() {
  local respuesta
  respuesta=$(oci "$@" --raw-output 2>"$TRABAJO/error") || { cat "$TRABAJO/error" >&2; return 1; }
  grep -m1 '^ocid1' <<<"$respuesta" || true
}
# Id del recurso llamado $N que siga vivo (grupo, configuración o rearme)
vivo() { primero "$@" -c "$T" --all --query "data[?\"display-name\"=='$N' && !starts_with(\"lifecycle-state\" || 'x', 'TERMINAT')].id | [0]"; }
# Máquina que ya tiene el grupo
del_grupo() { [ -z "$1" ] || primero compute-management instance-pool list-instances -c "$T" --instance-pool-id "$1" --all --query 'data[0].id'; }
# La del grupo o, si ya está suelta, la que se llama $N
maquina() {
  local id
  id=$(del_grupo "$1")
  [ -n "$id" ] || id=$(vivo compute instance list)
  echo "$id"
}

crear_red() {
  local red salida rutas lista
  red=$(primero network vcn list -c "$T" --display-name "$N-red" --lifecycle-state AVAILABLE --query 'data[0].id')
  [ -n "$red" ] || red=$(oci network vcn create -c "$T" --display-name "$N-red" --cidr-blocks '["10.0.0.0/16"]' \
    --dns-label "$N" --wait-for-state AVAILABLE --query 'data.id' --raw-output)
  salida=$(primero network internet-gateway list -c "$T" --vcn-id "$red" --query 'data[0].id')
  [ -n "$salida" ] || salida=$(oci network internet-gateway create -c "$T" --vcn-id "$red" --is-enabled true \
    --display-name "$N-internet" --wait-for-state AVAILABLE --query 'data.id' --raw-output)
  rutas=$(primero network vcn get --vcn-id "$red" --query 'data."default-route-table-id"')
  oci network route-table update --rt-id "$rutas" --force --route-rules \
    "[{\"destination\":\"0.0.0.0/0\",\"destinationType\":\"CIDR_BLOCK\",\"networkEntityId\":\"$salida\"}]" >/dev/null
  # Solo SSH (con llave), HTTP y HTTPS. La base de datos y la app nunca se abren
  python3 - > "$TRABAJO/puertos.json" <<'PY'
import json
def regla(protocolo, puerto, uso, opciones):
    return {"protocol": protocolo, "source": "0.0.0.0/0", "description": uso,
            opciones: {"destinationPortRange": {"min": puerto, "max": puerto}}}
print(json.dumps([
    regla("6", 22, "SSH con llave", "tcpOptions"), regla("6", 80, "HTTP (redirige a HTTPS)", "tcpOptions"),
    regla("6", 443, "HTTPS", "tcpOptions"), regla("17", 443, "HTTPS (HTTP/3)", "udpOptions"),
    {"protocol": "1", "source": "0.0.0.0/0", "description": "ICMP fragmentacion", "icmpOptions": {"type": 3, "code": 4}}]))
PY
  lista=$(primero network vcn get --vcn-id "$red" --query 'data."default-security-list-id"')
  oci network security-list update --security-list-id "$lista" --force \
    --ingress-security-rules "file://$TRABAJO/puertos.json" >/dev/null
  SUBRED=$(primero network subnet list -c "$T" --vcn-id "$red" --display-name "$N-publica" --lifecycle-state AVAILABLE --query 'data[0].id')
  [ -n "$SUBRED" ] || SUBRED=$(oci network subnet create -c "$T" --vcn-id "$red" --cidr-block 10.0.0.0/24 \
    --display-name "$N-publica" --dns-label publica --wait-for-state AVAILABLE --query 'data.id' --raw-output)
  export SUBRED
  echo "✅ Red pública con los puertos 22, 80 y 443"
}

pedir() {
  local llave="${1:?Falta la llave SSH pública (el texto o la ruta del archivo .pub)}" config grupo rearme
  if [ -f "$llave" ]; then cp "$llave" "$TRABAJO/llave.pub"; else printf '%s\n' "$llave" > "$TRABAJO/llave.pub"; fi
  ! grep -q 'PRIVATE KEY' "$TRABAJO/llave.pub" || { echo "Esa es la llave PRIVADA: usa la que termina en .pub" >&2; exit 1; }
  ssh-keygen -lf "$TRABAJO/llave.pub" >/dev/null || { echo "La llave pública no es válida" >&2; exit 1; }
  grupo=$(vivo compute-management instance-pool list)
  [ -z "$(maquina "$grupo")" ] || { estado; return; }
  crear_red

  AD=$(oci iam availability-domain list --query 'data[0].name' --raw-output)
  IMAGEN=$(primero compute image list -c "$T" --operating-system "Canonical Ubuntu" --operating-system-version "24.04" \
    --shape VM.Standard.A1.Flex --sort-by TIMECREATED --sort-order DESC --query 'data[0].id')
  [ -n "$IMAGEN" ] || { echo "Oracle no ofrece Ubuntu 24.04 para ARM en esta región" >&2; exit 1; }
  export AD IMAGEN TRABAJO
  python3 - <<'PY'
import json, os
e = os.environ
def guardar(nombre, datos):
    with open(f"{e['TRABAJO']}/{nombre}.json", "w") as f:
        json.dump(datos, f)
with open(f"{e['TRABAJO']}/llave.pub") as f:
    llave = f.read().strip()
guardar("maquina", {"instanceType": "compute", "launchDetails": {
    "compartmentId": e["T"], "displayName": e["N"], "shape": "VM.Standard.A1.Flex",
    "shapeConfig": {"ocpus": 1.0, "memoryInGBs": 4.0},
    "sourceDetails": {"sourceType": "image", "imageId": e["IMAGEN"]},
    "createVnicDetails": {"assignPublicIp": True},
    "metadata": {"ssh_authorized_keys": llave},
    "instanceOptions": {"areLegacyImdsEndpointsDisabled": True}}})
guardar("lugar", [{"availabilityDomain": e["AD"], "primarySubnetId": e["SUBRED"]}])
PY

  # Un grupo ("instance pool") de UNA máquina: si no hay espacio, Oracle lo reintenta hasta 24 horas
  config=$(vivo compute-management instance-configuration list)
  [ -n "$config" ] || config=$(oci compute-management instance-configuration create -c "$T" --display-name "$N" \
    --instance-details "file://$TRABAJO/maquina.json" --query 'data.id' --raw-output)
  [ -n "$grupo" ] || grupo=$(oci compute-management instance-pool create -c "$T" --display-name "$N" \
    --instance-configuration-id "$config" --placement-configurations "file://$TRABAJO/lugar.json" --size 1 \
    --query 'data.id' --raw-output)
  echo "✅ Oracle ya está pidiendo la máquina"

  # Por su cuenta, Oracle espacia cada vez más los intentos y a las 24 horas se rinde. Dos horarios lo evitan:
  # "encender" el grupo cada 5 minutos fuerza un intento (a una máquina ya creada no le hace nada) y, por si
  # se rindió y lo dejó en 0, cada hora vuelve a ponerse en 1
  rearme=$(rearme_id)
  if [ -z "$rearme" ]; then
    GRUPO="$grupo" python3 - > "$TRABAJO/rearme.json" <<'PY'
import json, os
e = os.environ
def horario(nombre, cron, **accion):
    return {"policyType": "scheduled", "displayName": nombre, "isEnabled": True, **accion,
            "executionSchedule": {"type": "cron", "timezone": "UTC", "expression": cron}}
print(json.dumps({"compartmentId": e["T"], "displayName": e["N"] + "-rearme", "isEnabled": True,
    "coolDownInSeconds": 300, "resource": {"type": "instancePool", "id": e["GRUPO"]}, "policies": [
        horario("insistir", "0 0/5 * * * ? *", resourceAction={"actionType": "power", "action": "START"}),
        horario("volver-a-pedir", "0 7 * * * ? *", capacity={"initial": 1, "min": 1, "max": 1})]}))
PY
    oci autoscaling configuration create --from-json "file://$TRABAJO/rearme.json" >/dev/null
  fi
  echo "✅ Si no hay espacio, lo intenta cada 5 minutos, día y noche"
  echo "   Mira cómo va con:  bash $0 estado"
}

rearme_id() {
  primero autoscaling configuration list -c "$T" --all --query "data[?\"display-name\"=='$N-rearme'].id | [0]"
}

estado() {
  local grupo id intentos
  grupo=$(vivo compute-management instance-pool list)
  id=$(maquina "$grupo")
  if [ -n "$id" ]; then
    echo "✅ Hay máquina: $(oci compute instance get --instance-id "$id" --query 'data."lifecycle-state"' --raw-output)"
    echo "   IP pública: $(oci compute instance list-vnics --instance-id "$id" --query 'data[0]."public-ip"' --raw-output)"
    [ -z "$grupo" ] || echo "   Siguiente paso:  bash $0 soltar"
    return
  fi
  [ -n "$grupo" ] || { echo "No hay ninguna petición en marcha."; return; }
  intentos=$(oci work-requests work-request list -c "$T" --resource-id "$grupo" --all --query 'data[]."time-accepted"' \
    --output json | grep -oE '[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9:]+' | sort || true)
  echo "⏳ Todavía no hay espacio. Oracle lo intenta cada 5 minutos."
  [ -z "$intentos" ] || echo "   Último intento: $(tail -1 <<<"$intentos" | tr T ' ') (hora UTC)"
}

soltar() {
  local grupo id rearme quedan
  grupo=$(vivo compute-management instance-pool list)
  [ -n "$grupo" ] || { echo "No hay ninguna petición en marcha."; return; }
  id=$(maquina "$grupo")
  [ -n "$id" ] || { echo "Todavía no hay máquina: no cambio nada." >&2; exit 1; }
  rearme=$(rearme_id)
  [ -z "$rearme" ] || oci autoscaling configuration delete --auto-scaling-configuration-id "$rearme" --force
  [ -z "$(del_grupo "$grupo")" ] || oci compute-management instance-pool-instance detach --instance-pool-id "$grupo" \
    --instance-id "$id" --is-decrement-size true --is-auto-terminate false --wait-for-state SUCCEEDED >/dev/null \
    || { echo "Oracle está ocupado con el grupo: no cambié la máquina. Repite en un minuto." >&2; exit 1; }
  # Borrar un grupo borra sus máquinas: solo se borra si Oracle confirma que ya está vacío
  quedan=$(oci compute-management instance-pool list-instances -c "$T" --instance-pool-id "$grupo" --all --query 'length(data)' --raw-output)
  [ "$quedan" = 0 ] || { echo "El grupo aún tiene máquinas ($quedan): no lo borro. Repite en un minuto." >&2; exit 1; }
  oci compute-management instance-pool terminate --instance-pool-id "$grupo" --force
  oci compute instance update --instance-id "$id" --display-name "$N" --force >/dev/null
  echo "✅ La máquina queda suelta y Oracle ya no pide más. Sigue con el paso 4 de deploy/README.md"
}

case "${1:-}" in
  pedir) pedir "${2:-}" ;;
  estado) estado ;;
  soltar) soltar ;;
  *) sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; exit 1 ;;
esac
