#!/usr/bin/env bash
# Prueba de carga con ApacheBench (ab): 20 usuarios a la vez sobre las rutas públicas más usadas.
#   scripts/prueba-carga.sh [peticiones] [concurrencia]   →  backend/target/carga/resultado.txt
set -euo pipefail
source "$(dirname "$0")/lib/comun.sh"
N="${1:-2000}"; C="${2:-20}"
OUT="$ROOT/backend/target/carga"; mkdir -p "$OUT"
: > "$OUT/resultado.txt"
for ruta in "/categories" "/farms" "/search?q=naranja" "/farms/fundo-santa-rosa"; do
  ab -q -n "$N" -c "$C" "$API_URL$ruta" > "$OUT/ab.txt" 2>&1
  RPS=$(awk '/Requests per second/{print $4}' "$OUT/ab.txt")
  MEDIA=$(awk '/Time per request/ && /mean\)/{print $4; exit}' "$OUT/ab.txt")
  P95=$(awk '/ 95%/{print $2}' "$OUT/ab.txt")
  FALLAS=$(awk '/Failed requests/{print $3}' "$OUT/ab.txt")
  NO2XX=$(awk '/Non-2xx responses/{print $3}' "$OUT/ab.txt"); NO2XX=${NO2XX:-0}
  printf '%-28s %8s req/s · media %6s ms · p95 %4s ms · fallas %s · no-2xx %s\n' \
    "$ruta" "$RPS" "$MEDIA" "$P95" "$FALLAS" "$NO2XX" | tee -a "$OUT/resultado.txt"
done
log INFO "Prueba de carga ($N peticiones, $C concurrentes) guardada en $OUT/resultado.txt"
