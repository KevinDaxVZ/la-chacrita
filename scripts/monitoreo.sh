#!/usr/bin/env bash
# Herramientas de monitoreo locales: Prometheus (:9090) y Grafana (:3000, admin/chacrita o sin login)
#   scripts/monitoreo.sh start | stop | status
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BASE="${MONITOREO_HOME:-$HOME/.local/share/lachacrita-monitoreo}"
PROM=$(ls -d "$BASE"/prometheus-*/ | tail -1)
GRAF=$(ls -d "$BASE"/grafana-*/ | tail -1)
DATA="$BASE/data"; mkdir -p "$DATA/prometheus" "$DATA/grafana" "$DATA/logs"
export LACHACRITA_DASHBOARDS="$ROOT/monitoreo/grafana/dashboards"

corriendo() { [ -f "$DATA/$1.pid" ] && kill -0 "$(cat "$DATA/$1.pid")" 2>/dev/null; }

case "${1:-status}" in
  start)
    corriendo prometheus || { nohup "$PROM/prometheus" --config.file="$ROOT/monitoreo/prometheus.yml" \
        --storage.tsdb.path="$DATA/prometheus" --storage.tsdb.retention.time=15d \
        --web.listen-address=127.0.0.1:9090 > "$DATA/logs/prometheus.log" 2>&1 & echo $! > "$DATA/prometheus.pid"; }
    corriendo grafana || { nohup "$GRAF/bin/grafana" server --homepath "$GRAF" \
        --config "$ROOT/monitoreo/grafana/grafana.ini" \
        cfg:paths.data="$DATA/grafana" cfg:paths.logs="$DATA/logs" \
        cfg:paths.provisioning="$ROOT/monitoreo/grafana/provisioning" \
        > "$DATA/logs/grafana.out" 2>&1 & echo $! > "$DATA/grafana.pid"; }
    echo "Prometheus: http://localhost:9090   (alertas: /alerts)"
    echo "Grafana:    http://localhost:3000   (panel La Chacrita)"
    ;;
  stop)
    for s in grafana prometheus; do corriendo $s && kill "$(cat "$DATA/$s.pid")" && echo "$s detenido"; rm -f "$DATA/$s.pid"; done ;;
  status)
    for s in prometheus grafana; do corriendo $s && echo "$s: corriendo" || echo "$s: detenido"; done ;;
esac
