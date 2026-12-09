#!/usr/bin/env bash
# Instala (o actualiza) las tareas programadas de La Chacrita en el crontab del usuario.
#   scripts/instalar-cron.sh          instala      ·   scripts/instalar-cron.sh --quitar   las quita
set -euo pipefail
S="$(cd "$(dirname "$0")" && pwd)"
INI="# >>> La Chacrita (mantenimiento automático) >>>"
FIN="# <<< La Chacrita <<<"
ACTUAL=$(crontab -l 2>/dev/null | sed "/$INI/,/$FIN/d" || true)
if [ "${1:-}" = "--quitar" ]; then
  echo "$ACTUAL" | crontab - && echo "Tareas de La Chacrita quitadas del crontab"; exit 0
fi
{
  [ -n "$ACTUAL" ] && echo "$ACTUAL"
  cat <<CRON
$INI
# min hora día mes día-semana  comando
*/5 * * * *  "$S/healthcheck.sh"            >/dev/null 2>&1
0   2 * * *  "$S/backup.sh"                 >/dev/null 2>&1
0   4 * * 0  "$S/restore.sh" --verificar    >/dev/null 2>&1
30  4 * * 0  "$S/mantenimiento-semanal.sh"  >/dev/null 2>&1
0   5 1 * *  "$S/escaneo-dependencias.sh"   >/dev/null 2>&1
$FIN
CRON
} | crontab -
echo "Crontab instalado:"; crontab -l | sed -n "/$INI/,/$FIN/p"
