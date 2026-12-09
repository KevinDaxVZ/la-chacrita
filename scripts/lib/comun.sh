#!/usr/bin/env bash
# Configuración común de los scripts de mantenimiento (se puede cambiar con variables de entorno)
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PG_BIN="${PG_BIN:-$(ls -d /usr/lib/postgresql/*/bin | sort -V | tail -1)}"
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-5434}"
DB_NAME="${DB_NAME:-chacrita}"
DB_USER="${DB_USER:-chacrita}"
export PGPASSWORD="${DATABASE_PASSWORD:-chacrita}"
API_URL="${API_URL:-http://localhost:8080}"
# Regla 3-2-1: copia principal + segunda copia en otro disco/carpeta (+ nube con rclone si está configurado)
BACKUP_DIR="${BACKUP_DIR:-$HOME/lachacrita-respaldos}"
BACKUP_COPIA_DIR="${BACKUP_COPIA_DIR:-$HOME/Documentos/lachacrita-respaldos-copia}"
RCLONE_REMOTO="${RCLONE_REMOTO:-}"          # ej. gdrive:lachacrita (opcional)
RETENCION_DIAS="${RETENCION_DIAS:-14}"
RETENCION_SEMANAS="${RETENCION_SEMANAS:-8}"
LOG_DIR="${LOG_DIR:-$ROOT/backend/logs}"
MEDIA_DIR="${MEDIA_DIR:-$ROOT/backend/media}"
mkdir -p "$LOG_DIR"
LOG_FILE="$LOG_DIR/mantenimiento.log"

# log NIVEL mensaje  →  misma forma que los logs de la app: fecha nivel [script] mensaje
log() {
  local nivel="$1"; shift
  printf '%s %-5s [%s] %s\n' "$(date '+%Y-%m-%d %H:%M:%S')" "$nivel" "$(basename "$0" .sh)" "$*" | tee -a "$LOG_FILE"
}

# Aviso en el escritorio (si hay sesión gráfica) además del log
alerta() {
  log ERROR "$*"
  command -v notify-send >/dev/null && DISPLAY="${DISPLAY:-:0}" \
    DBUS_SESSION_BUS_ADDRESS="${DBUS_SESSION_BUS_ADDRESS:-unix:path=/run/user/$(id -u)/bus}" \
    notify-send -u critical "La Chacrita" "$*" 2>/dev/null || true
}

psql_db() { "$PG_BIN/psql" -h "$DB_HOST" -p "$DB_PORT" -U "$DB_USER" -v ON_ERROR_STOP=1 -qtAX "$@"; }
