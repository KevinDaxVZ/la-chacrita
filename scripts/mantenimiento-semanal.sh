#!/usr/bin/env bash
# Mantenimiento preventivo semanal (cron domingo 04:30): base de datos, logs y espacio.
set -euo pipefail
source "$(dirname "$0")/lib/comun.sh"
log INFO "Inicio del mantenimiento semanal"

# 1) PostgreSQL: VACUUM recupera espacio de filas borradas y ANALYZE actualiza estadísticas del planificador
TABLAS=$(psql_db -d "$DB_NAME" -c "select tablename from pg_tables where schemaname = 'public'")
for t in $TABLAS; do psql_db -d "$DB_NAME" -c "VACUUM (ANALYZE) $t"; done
log INFO "VACUUM ANALYZE completado en $(echo "$TABLAS" | wc -w) tablas"

# 2) Tamaño de la base y de las tablas más grandes (para ver tendencia de crecimiento)
log INFO "Tamaño de la base: $(psql_db -d "$DB_NAME" -c "select pg_size_pretty(pg_database_size('$DB_NAME'))")"
psql_db -d "$DB_NAME" -F ' ' -c "select relname, pg_size_pretty(pg_total_relation_size(relid)) from pg_statio_user_tables
  order by pg_total_relation_size(relid) desc limit 5" | while read -r t s; do log INFO "  tabla $t: $s"; done

# 3) Logs: logback ya rota y borra a los 30 días; aquí se limpian restos (> 90 días) y el log de mantenimiento
BORRADOS=$(find "$LOG_DIR" -type f \( -name '*.gz' -o -name '*.log.*' \) -mtime +90 -print -delete | wc -l)
if [ -f "$LOG_FILE" ] && [ "$(stat -c %s "$LOG_FILE")" -gt $((5 * 1024 * 1024)) ]; then
  gzip -c "$LOG_FILE" > "$LOG_FILE.$(date +%F).gz" && : > "$LOG_FILE"
fi
log INFO "Logs antiguos eliminados: $BORRADOS · espacio de logs: $(du -sh "$LOG_DIR" | cut -f1)"

# 4) Bases temporales que hayan quedado de pruebas de restauración interrumpidas
for db in $(psql_db -d postgres -c "select datname from pg_database where datname like 'chacrita_verif_%'"); do
  psql_db -d postgres -c "DROP DATABASE IF EXISTS $db" && log WARN "Base temporal $db eliminada"
done

# 5) Espacio en disco y respaldos
log INFO "Disco: $(df -h --output=pcent,avail "$ROOT" | tail -1 | xargs) · respaldos: $(du -sh "$BACKUP_DIR" 2>/dev/null | cut -f1)"
log INFO "Mantenimiento semanal terminado"
