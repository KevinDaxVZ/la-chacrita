#!/usr/bin/env bash
# Despliegue del backend con Maven en esta máquina (servicio systemd de usuario, sin sudo):
#   1) ./mvnw clean verify  → compila, corre las pruebas y genera target/lachacrita.jar
#   2) guarda la versión anterior y copia el .jar nuevo a ~/.local/share/lachacrita-app
#   3) instala/reinicia el servicio "lachacrita" y espera /actuator/health = UP
#   4) si no levanta en 90 s, vuelve a la versión anterior (rollback)
#   scripts/desplegar.sh            ·  scripts/desplegar.sh --rollback   ·  scripts/desplegar.sh --detener
set -euo pipefail
source "$(dirname "$0")/lib/comun.sh"
APP="$HOME/.local/share/lachacrita-app"
UNIT="$HOME/.config/systemd/user/lachacrita.service"
mkdir -p "$APP" "$(dirname "$UNIT")"

esperar_salud() {
  for _ in $(seq 1 45); do
    curl -s -m 2 "$API_URL/actuator/health" | grep -q '"status":"UP"' && return 0
    sleep 2
  done
  return 1
}

case "${1:-}" in
  --detener) systemctl --user disable --now lachacrita; log INFO "Servicio detenido"; exit 0 ;;
  --rollback)
    [ -f "$APP/lachacrita.jar.anterior" ] || { log ERROR "No hay versión anterior"; exit 1; }
    mv "$APP/lachacrita.jar.anterior" "$APP/lachacrita.jar"
    systemctl --user restart lachacrita
    esperar_salud && log WARN "Rollback hecho: versión anterior en línea" || alerta "Rollback sin éxito"
    exit 0 ;;
esac

log INFO "Despliegue: compilando y probando con Maven"
(cd "$ROOT/backend" && ./mvnw -q clean verify)
[ -f "$APP/lachacrita.jar" ] && cp "$APP/lachacrita.jar" "$APP/lachacrita.jar.anterior"
cp "$ROOT/backend/target/lachacrita.jar" "$APP/lachacrita.jar"

cat > "$UNIT" <<UNITEOF
[Unit]
Description=La Chacrita API (Spring Boot) - servicio local
After=network-online.target

[Service]
WorkingDirectory=$ROOT/backend
Environment="LOG_DIR=$ROOT/backend/logs"
ExecStart=/usr/bin/java -Xms256m -Xmx512m -XX:+ExitOnOutOfMemoryError -jar $APP/lachacrita.jar
Restart=on-failure
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=default.target
UNITEOF

systemctl --user daemon-reload
systemctl --user enable lachacrita >/dev/null 2>&1
systemctl --user restart lachacrita
log INFO "Servicio reiniciado, esperando /actuator/health"
if esperar_salud; then
  VERSION=$(curl -s "$API_URL/actuator/info" | grep -o '"time":"[^"]*"' | head -1)
  log INFO "Despliegue OK: API UP en $API_URL ($VERSION)"
else
  alerta "La versión nueva no levantó: haciendo rollback"
  exec "$0" --rollback
fi
