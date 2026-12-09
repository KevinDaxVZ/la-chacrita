"""Revisa las librerías del backend contra la base pública de vulnerabilidades OSV (osv.dev),
que reúne los avisos de GitHub Security Advisories y NVD (CVE). Solo envía nombre y versión."""
import json
import re
import sys
import urllib.request
from datetime import date

deps_file, out_md = sys.argv[1], sys.argv[2]
deps = []
for line in open(deps_file, encoding="utf-8"):
    m = re.match(r"\s+([\w.\-]+):([\w.\-]+):jar:([\w.\-]+):(\w+)", line)
    if m:
        deps.append({"group": m[1], "artifact": m[2], "version": m[3], "scope": m[4]})

queries = [{"package": {"ecosystem": "Maven", "name": f"{d['group']}:{d['artifact']}"}, "version": d["version"]}
           for d in deps]
req = urllib.request.Request("https://api.osv.dev/v1/querybatch", data=json.dumps({"queries": queries}).encode(),
                             headers={"Content-Type": "application/json"})
results = json.load(urllib.request.urlopen(req, timeout=60))["results"]


def detail(vid):
    with urllib.request.urlopen(f"https://api.osv.dev/v1/vulns/{vid}", timeout=30) as r:
        return json.load(r)


def severity(v):
    s = (v.get("database_specific") or {}).get("severity")
    return (s or "SIN DATO").upper()


def fixed_in(v, name):
    for a in v.get("affected", []):
        if a.get("package", {}).get("name") == name:
            for rng in a.get("ranges", []):
                for ev in rng.get("events", []):
                    if "fixed" in ev:
                        return ev["fixed"]
    return "-"


findings = []
for d, res in zip(deps, results):
    for v in res.get("vulns", []) or []:
        info = detail(v["id"])
        name = f"{d['group']}:{d['artifact']}"
        findings.append({"lib": f"{name}:{d['version']}", "id": v["id"],
                         "cve": ", ".join(a for a in info.get("aliases", []) if a.startswith("CVE")) or "-",
                         "sev": severity(info), "fixed": fixed_in(info, name),
                         "summary": (info.get("summary") or "").strip()[:120]})

order = {"CRITICAL": 0, "HIGH": 1, "MODERATE": 2, "MEDIUM": 2, "LOW": 3}
findings.sort(key=lambda f: order.get(f["sev"], 9))
count = {}
for f in findings:
    count[f["sev"]] = count.get(f["sev"], 0) + 1

with open(out_md, "w", encoding="utf-8") as o:
    o.write(f"# Escaneo de dependencias (SCA) — {date.today().isoformat()}\n\n")
    o.write(f"Fuente: base OSV (osv.dev: GitHub Advisories + NVD). Librerías revisadas: **{len(deps)}** "
            "(directas y transitivas del backend).\n\n")
    o.write("Resultado: " + (", ".join(f"{k}: {v}" for k, v in count.items()) if findings
                             else "**sin vulnerabilidades conocidas**") + "\n\n")
    if findings:
        o.write("| Severidad | Librería | Aviso | CVE | Corregido en | Resumen |\n|---|---|---|---|---|---|\n")
        for f in findings:
            o.write(f"| {f['sev']} | `{f['lib']}` | {f['id']} | {f['cve']} | {f['fixed']} | {f['summary']} |\n")
print(f"Librerías: {len(deps)} · hallazgos: {len(findings)} {count}")
print(f"Reporte: {out_md}")
