#!/usr/bin/env bash
# Levanta todo en desarrollo: PostgreSQL (:5434) + backend Spring Boot (:8080) + frontend Next.js (:3002)
# Si el backend ya corre como servicio (scripts/desplegar.sh), solo levanta el frontend.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
"$ROOT/scripts/dev-db.sh" status >/dev/null 2>&1 || "$ROOT/scripts/dev-db.sh" start
trap 'kill 0' EXIT
if curl -s -m 2 http://localhost:8080/actuator/health | grep -q '"status":"UP"'; then
  echo "Backend ya en línea (servicio systemd lachacrita) en :8080"
else
  (cd "$ROOT/backend" && ./mvnw -q spring-boot:run) &
fi
(cd "$ROOT/frontend" && pnpm dev --port 3002) &
wait
