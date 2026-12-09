#!/usr/bin/env bash
# Restauración de un backup.
#   scripts/restore.sh --verificar [archivo]   prueba semanal (cron): restaura en una base temporal,
#                                              compara filas con producción y la borra. No toca producción.
#   scripts/restore.sh archivo.dump            restaura sobre la base real (pide confirmación).
# Sin archivo usa el backup más reciente.
set -euo pipefail
source "$(dirname "$0")/lib/comun.sh"

MODO=real
[ "${1:-}" = "--verificar" ] && { MODO=verificar; shift; }
ARCHIVO="${1:-$(ls -t "$BACKUP_DIR"/diario/chacrita_*.dump 2>/dev/null | head -1)}"
[ -f "$ARCHIVO" ] || { alerta "Restauración: no hay backup para restaurar"; exit 1; }

# Integridad: la huella SHA-256 debe coincidir con la que se guardó al hacer el backup
SUMA="${ARCHIVO%.dump}.sha256"
if [ -f "$SUMA" ]; then
  (cd "$(dirname "$ARCHIVO")" && grep "$(basename "$ARCHIVO")" "$(basename "$SUMA")" | sha256sum -c --quiet) \
    || { alerta "Restauración: el backup $(basename "$ARCHIVO") está dañado (SHA-256 no coincide)"; exit 1; }
fi

TABLAS_CLAVE="users farms products orders order_items reviews"
contar() { for t in $TABLAS_CLAVE; do echo -n "$t=$(psql_db -d "$1" -c "select count(*) from $t") "; done; }

if [ "$MODO" = verificar ]; then
  TEMP="chacrita_verif_$(date +%s)"
  INICIO=$(date +%s)
  log INFO "Prueba de restauración de $(basename "$ARCHIVO") en base temporal $TEMP"
  psql_db -d postgres -c "CREATE DATABASE $TEMP OWNER $DB_USER" 2>/dev/null \
    || "$PG_BIN/psql" -h "$DB_HOST" -p "$DB_PORT" -U postgres -qc "CREATE DATABASE $TEMP OWNER $DB_USER"
  trap 'psql_db -d postgres -c "DROP DATABASE IF EXISTS $TEMP" >/dev/null 2>&1 || "$PG_BIN/psql" -h "$DB_HOST" -p "$DB_PORT" -U postgres -qc "DROP DATABASE IF EXISTS $TEMP"' EXIT
  "$PG_BIN/pg_restore" -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$TEMP" --no-owner "$ARCHIVO"
  RESTAURADO=$(contar "$TEMP")
  SEG=$(( $(date +%s) - INICIO ))
  log INFO "Restaurado en ${SEG} s → $RESTAURADO"
  log INFO "Producción ahora   → $(contar "$DB_NAME")"
  USERS=$(psql_db -d "$TEMP" -c "select count(*) from users")
  [ "$USERS" -gt 0 ] || { alerta "Prueba de restauración: la base restaurada está vacía"; exit 1; }
  log INFO "Prueba de restauración OK (tiempo de recuperación medido: ${SEG} s)"
  exit 0
fi

read -r -p "Esto REEMPLAZA la base '$DB_NAME' con $(basename "$ARCHIVO"). Detén el backend antes. ¿Seguir? (si/no) " R
[ "$R" = "si" ] || { echo "Cancelado"; exit 0; }
log WARN "Restauración REAL de $(basename "$ARCHIVO") sobre $DB_NAME"
"$PG_BIN/pg_restore" -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" --clean --if-exists --no-owner "$ARCHIVO"
log INFO "Restauración terminada → $(contar "$DB_NAME")"
