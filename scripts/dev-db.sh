#!/usr/bin/env bash
# PostgreSQL local sin Docker ni sudo: un cluster propio en ~/.local/share/lachacrita-java-pg (puerto 5434)
#   scripts/dev-db.sh start | stop | status | reset
set -euo pipefail
PG=$(ls -d /usr/lib/postgresql/*/bin | sort -V | tail -1)
D="$HOME/.local/share/lachacrita-java-pg"
PORT=5434

case "${1:-start}" in
  start)
    if [ ! -d "$D" ]; then
      "$PG/initdb" -D "$D" -U postgres --auth=trust -E UTF8 --locale=C.UTF-8 >/dev/null
      FRESH=1
    fi
    "$PG/pg_ctl" -D "$D" -o "-p $PORT -k $D -c listen_addresses=localhost" -l "$D/server.log" -w start
    if [ "${FRESH:-0}" = 1 ]; then
      psql -h localhost -p $PORT -U postgres -c "CREATE ROLE chacrita LOGIN PASSWORD 'chacrita';" \
        -c "CREATE DATABASE chacrita OWNER chacrita;"
    fi
    ;;
  stop) "$PG/pg_ctl" -D "$D" stop ;;
  status) "$PG/pg_ctl" -D "$D" status ;;
  reset)
    # Borra la base y la vuelve a crear vacía (el backend carga los datos demo al arrancar)
    psql -h localhost -p $PORT -U postgres -c "DROP DATABASE IF EXISTS chacrita;" \
      -c "CREATE DATABASE chacrita OWNER chacrita;"
    rm -rf "$(dirname "$0")/../backend/media"
    ;;
esac
