#!/usr/bin/env bash
# Prueba de seguridad SCA: busca vulnerabilidades conocidas (CVE) en las librerías del backend.
#   scripts/escaneo-dependencias.sh   →  backend/target/seguridad/dependencias.md
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/backend/target/seguridad"
mkdir -p "$OUT"
(cd "$ROOT/backend" && ./mvnw -q dependency:list -DincludeScope=runtime -DoutputFile="$OUT/dependencias.txt")
python3 "$ROOT/scripts/lib/osv_scan.py" "$OUT/dependencias.txt" "$OUT/dependencias.md"
