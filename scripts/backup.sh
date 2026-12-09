#!/usr/bin/env bash
# Backup diario (cron 02:00): base de datos + fotos, comprimido, verificado y con rotación.
#   scripts/backup.sh            → $BACKUP_DIR/diario/chacrita_AAAA-MM-DD_HHMM.dump (+ media .tar.gz + .sha256)
# Los domingos además guarda una copia semanal. Conserva 14 diarios y 8 semanales. Copia a un 2.º destino.
set -euo pipefail
source "$(dirname "$0")/lib/comun.sh"

STAMP="$(date +%F_%H%M)"
DIARIO="$BACKUP_DIR/diario"; SEMANAL="$BACKUP_DIR/semanal"
mkdir -p "$DIARIO" "$SEMANAL"
DUMP="$DIARIO/chacrita_$STAMP.dump"
INICIO=$(date +%s)
log INFO "Inicio del backup de '$DB_NAME' ($DB_HOST:$DB_PORT)"

# 1) Base de datos: formato custom de pg_dump (comprimido, permite restaurar tablas sueltas)
if ! "$PG_BIN/pg_dump" -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -d "$DB_NAME" -Fc -Z 6 -f "$DUMP.tmp"; then
  rm -f "$DUMP.tmp"; alerta "Backup FALLÓ: pg_dump no pudo leer la base"; exit 1
fi
mv "$DUMP.tmp" "$DUMP"

# 2) Verificación de integridad: el archivo se puede leer completo y trae las tablas principales
TABLAS=$("$PG_BIN/pg_restore" --list "$DUMP" | grep -c "TABLE DATA" || true)
if [ "$TABLAS" -lt 12 ]; then
  alerta "Backup INCOMPLETO: solo $TABLAS tablas en $DUMP"; exit 1
fi

# 3) Fotos subidas por los agricultores
if [ -d "$MEDIA_DIR" ]; then
  tar -czf "$DIARIO/media_$STAMP.tar.gz" -C "$(dirname "$MEDIA_DIR")" "$(basename "$MEDIA_DIR")"
fi

# 4) Huella SHA-256 para detectar archivos dañados al restaurar
(cd "$DIARIO" && sha256sum "chacrita_$STAMP.dump" $( [ -f "media_$STAMP.tar.gz" ] && echo "media_$STAMP.tar.gz") \
  > "chacrita_$STAMP.sha256")

# 5) Copia semanal (domingo)
if [ "$(date +%u)" = 7 ]; then
  cp "$DIARIO"/*_"$STAMP".* "$SEMANAL"/
  log INFO "Copia semanal guardada"
fi

# 6) Rotación: borra lo que pasó la retención
BORRADOS=$(find "$DIARIO" -type f -mtime +"$RETENCION_DIAS" -print -delete | wc -l)
BORRADOS=$((BORRADOS + $(find "$SEMANAL" -type f -mtime +$((RETENCION_SEMANAS * 7)) -print -delete | wc -l)))

# 7) Regla 3-2-1: segunda copia en otro destino (otro disco / carpeta sincronizada) y nube opcional
mkdir -p "$BACKUP_COPIA_DIR"
rsync -a --delete "$BACKUP_DIR"/ "$BACKUP_COPIA_DIR"/ 2>/dev/null || cp -a "$BACKUP_DIR"/. "$BACKUP_COPIA_DIR"/
if [ -n "$RCLONE_REMOTO" ] && command -v rclone >/dev/null; then
  rclone sync "$BACKUP_DIR" "$RCLONE_REMOTO" && log INFO "Copia en la nube: $RCLONE_REMOTO"
fi

TAM=$(du -h "$DUMP" | cut -f1)
log INFO "Backup OK: $(basename "$DUMP") ($TAM, $TABLAS tablas) en $(( $(date +%s) - INICIO )) s · rotados: $BORRADOS"
