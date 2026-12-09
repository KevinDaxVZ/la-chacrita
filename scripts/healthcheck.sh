#!/usr/bin/env bash
# Chequeo de salud (cron cada 5 min): API, base de datos, disco y antigüedad del último backup.
# Si la API está caída intenta reiniciarla (servicio systemd) y avisa. Escribe en logs/mantenimiento.log.
set -uo pipefail
source "$(dirname "$0")/lib/comun.sh"
PROBLEMAS=0

# 1) API + BD (Actuator agrega el estado de la base y del disco)
RESP=$(curl -s -m 5 "$API_URL/actuator/health" || true)
if echo "$RESP" | grep -q '"status":"UP"'; then
  T=$(curl -s -o /dev/null -m 5 -w '%{time_total}' "$API_URL/categories" || echo 9)
  MS=$(awk "BEGIN{printf \"%d\", $T*1000}")
  [ "$MS" -gt 800 ] && { log WARN "API lenta: /categories respondió en ${MS} ms"; PROBLEMAS=1; }
else
  alerta "API caída o con fallas: ${RESP:-sin respuesta}"
  PROBLEMAS=1
  if systemctl --user is-enabled lachacrita >/dev/null 2>&1; then
    systemctl --user restart lachacrita && log WARN "Servicio lachacrita reiniciado automáticamente"
  fi
fi

# 2) Disco: advertencia desde 85 % de uso, alerta crítica desde 92 %
USO=$(df --output=pcent "$ROOT" | tail -1 | tr -dc '0-9')
if [ "$USO" -ge 92 ]; then alerta "Disco al ${USO}%"; PROBLEMAS=1
elif [ "$USO" -ge 85 ]; then log WARN "Disco al ${USO}% (limpiar antes de llegar a 92 %)"; fi

# 3) El backup diario debe tener menos de 26 h; si falta (equipo apagado a las 02:00) se genera ahora
ULTIMO=$(ls -t "$BACKUP_DIR"/diario/chacrita_*.dump 2>/dev/null | head -1)
if [ -z "$ULTIMO" ] || [ $(( $(date +%s) - $(stat -c %Y "$ULTIMO") )) -gt $((26 * 3600)) ]; then
  log WARN "No hay backup de las últimas 26 h: se ejecuta backup.sh ahora"
  "$(dirname "$0")/backup.sh" || { alerta "No se pudo generar el backup pendiente"; PROBLEMAS=1; }
  ULTIMO=$(ls -t "$BACKUP_DIR"/diario/chacrita_*.dump 2>/dev/null | head -1)
fi

# 4) Errores nuevos en la app en los últimos 5 minutos
ERR=$(find "$LOG_DIR" -name errores.log -mmin -5 -size +0 2>/dev/null | head -1)
[ -n "$ERR" ] && { log WARN "Hay errores recientes en logs/errores.log: $(tail -1 "$ERR" | cut -c1-150)"; PROBLEMAS=1; }

[ "$PROBLEMAS" = 0 ] && log INFO "Salud OK: API UP · disco ${USO}% · último backup $(basename "${ULTIMO:-ninguno}")"
exit "$PROBLEMAS"
