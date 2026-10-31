#!/usr/bin/env bash
# Levanta todo en desarrollo: PostgreSQL (:5434) + backend Spring Boot (:8080) + frontend Next.js (:3002)
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
"$ROOT/scripts/dev-db.sh" status >/dev/null 2>&1 || "$ROOT/scripts/dev-db.sh" start
trap 'kill 0' EXIT
(cd "$ROOT/backend" && ./mvnw -q spring-boot:run) &
(cd "$ROOT/frontend" && pnpm dev --port 3002) &
wait
