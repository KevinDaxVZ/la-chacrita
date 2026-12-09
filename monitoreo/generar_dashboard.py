"""Genera grafana/dashboards/lachacrita.json (panel de monitoreo de La Chacrita)."""
import json
from pathlib import Path

DS = {"type": "prometheus", "uid": "prometheus"}
panels, pid = [], 0


def add(kind, title, targets, x, y, w, h, unit=None, desc="", thresholds=None, extra=None):
    global pid
    pid += 1
    p = {"id": pid, "type": kind, "title": title, "description": desc, "datasource": DS,
         "gridPos": {"x": x, "y": y, "w": w, "h": h},
         "targets": [{"refId": chr(65 + i), "expr": e, "legendFormat": l, "datasource": DS}
                     for i, (e, l) in enumerate(targets)],
         "fieldConfig": {"defaults": {}, "overrides": []}, "options": {}}
    d = p["fieldConfig"]["defaults"]
    if unit:
        d["unit"] = unit
    if thresholds:
        d["thresholds"] = {"mode": "absolute", "steps": thresholds}
        d["color"] = {"mode": "thresholds"}
    if kind == "timeseries":
        d["custom"] = {"lineWidth": 2, "fillOpacity": 10, "showPoints": "never"}
        p["options"] = {"legend": {"displayMode": "list", "placement": "bottom"}, "tooltip": {"mode": "multi"}}
    if kind == "stat":
        p["options"] = {"colorMode": "background", "graphMode": "area", "reduceOptions": {"calcs": ["lastNotNull"]}}
    if extra:
        p.update(extra)
    panels.append(p)


def row(title, y):
    global pid
    pid += 1
    panels.append({"id": pid, "type": "row", "title": title, "collapsed": False,
                   "gridPos": {"x": 0, "y": y, "w": 24, "h": 1}, "panels": []})


G, A, R = "green", "orange", "red"
row("Salud del sistema", 0)
add("stat", "API", [('up{job="lachacrita-api"}', "")], 0, 1, 4, 4,
    desc="1 = responde, 0 = caída", thresholds=[{"color": R, "value": None}, {"color": G, "value": 1}],
    extra={"fieldConfig": {"defaults": {"mappings": [{"type": "value", "options": {
        "1": {"text": "EN LÍNEA"}, "0": {"text": "CAÍDA"}}}],
        "thresholds": {"mode": "absolute", "steps": [{"color": R, "value": None}, {"color": G, "value": 1}]},
        "color": {"mode": "thresholds"}}, "overrides": []}})
add("stat", "Tiempo en línea", [('process_uptime_seconds{job="lachacrita-api"}', "")], 4, 1, 4, 4, unit="s",
    thresholds=[{"color": "blue", "value": None}])
add("stat", "Peticiones / s", [('sum(rate(http_server_requests_seconds_count{uri!~"/actuator.*"}[1m]))', "")],
    8, 1, 4, 4, unit="reqps", thresholds=[{"color": "blue", "value": None}])
add("stat", "Latencia p95", [('histogram_quantile(0.95, sum by (le) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*"}[5m])))', "")],
    12, 1, 4, 4, unit="s", desc="Meta: menos de 300 ms",
    thresholds=[{"color": G, "value": None}, {"color": A, "value": 0.3}, {"color": R, "value": 0.8}])
add("stat", "Errores 5xx (5 min)", [('sum(increase(http_server_requests_seconds_count{status=~"5.."}[5m])) or vector(0)', "")],
    16, 1, 4, 4, thresholds=[{"color": G, "value": None}, {"color": R, "value": 1}])
add("stat", "Disco libre", [('disk_free_bytes{job="lachacrita-api"} / disk_total_bytes{job="lachacrita-api"}', "")],
    20, 1, 4, 4, unit="percentunit",
    thresholds=[{"color": R, "value": None}, {"color": A, "value": 0.10}, {"color": G, "value": 0.20}])

row("Negocio (La Chacrita)", 5)
add("stat", "Pedidos pendientes", [('chacrita_pedidos{estado="pending"}', "")], 0, 6, 4, 4,
    thresholds=[{"color": "blue", "value": None}])
add("stat", "Pedidos entregados", [('chacrita_pedidos{estado="delivered"}', "")], 4, 6, 4, 4,
    thresholds=[{"color": G, "value": None}])
add("stat", "Usuarios", [("chacrita_usuarios", "")], 8, 6, 4, 4, thresholds=[{"color": "purple", "value": None}])
add("stat", "Chacras", [("chacrita_chacras", "")], 12, 6, 4, 4, thresholds=[{"color": "purple", "value": None}])
add("stat", "Productos sin stock", [("chacrita_productos_sin_stock", "")], 16, 6, 4, 4,
    thresholds=[{"color": G, "value": None}, {"color": A, "value": 1}])
add("stat", "Vencidos sin procesar (cron)", [("chacrita_pedidos_vencidos_sin_procesar", "")], 20, 6, 4, 4,
    desc="Si no vuelve a 0, el cron de vencimiento no está corriendo",
    thresholds=[{"color": G, "value": None}, {"color": R, "value": 1}])
add("timeseries", "Pedidos por estado", [("chacrita_pedidos", "{{estado}}")], 0, 10, 12, 8)
add("timeseries", "Códigos SMS bloqueados (última hora)", [("chacrita_otp_bloqueados_ultima_hora", "bloqueados")],
    12, 10, 12, 8, desc="Sube si alguien prueba códigos al azar (fuerza bruta)")

row("Rendimiento HTTP", 18)
add("timeseries", "Peticiones por segundo (por código)",
    [('sum by (status) (rate(http_server_requests_seconds_count{uri!~"/actuator.*"}[1m]))', "{{status}}")],
    0, 19, 12, 8, unit="reqps")
add("timeseries", "Tiempo de respuesta (p50 / p95 / p99)",
    [(f'histogram_quantile({q}, sum by (le) (rate(http_server_requests_seconds_bucket{{uri!~"/actuator.*"}}[5m])))', n)
     for q, n in [(0.5, "p50"), (0.95, "p95"), (0.99, "p99")]], 12, 19, 12, 8, unit="s")
add("timeseries", "Rutas más lentas (p95)",
    [('topk(5, histogram_quantile(0.95, sum by (le, uri) (rate(http_server_requests_seconds_bucket{uri!~"/actuator.*"}[5m]))))', "{{uri}}")],
    0, 27, 24, 8, unit="s")

row("JVM, base de datos y servidor", 35)
add("timeseries", "Memoria heap de Java", [('sum(jvm_memory_used_bytes{area="heap"})', "usada"),
                                           ('sum(jvm_memory_max_bytes{area="heap"} > 0)', "máximo")],
    0, 36, 8, 8, unit="bytes")
add("timeseries", "CPU", [("process_cpu_usage", "API"), ("system_cpu_usage", "servidor")], 8, 36, 8, 8,
    unit="percentunit")
add("timeseries", "Conexiones a PostgreSQL (Hikari)",
    [("hikaricp_connections_active", "activas"), ("hikaricp_connections_idle", "libres"),
     ("hikaricp_connections_pending", "en espera")], 16, 36, 8, 8)
add("timeseries", "Hilos y GC", [("jvm_threads_live_threads", "hilos"),
                                 ("sum(rate(jvm_gc_pause_seconds_count[5m])) * 60", "pausas GC / min")], 0, 44, 12, 8)
add("timeseries", "Carga del sistema (1 min)", [("system_load_average_1m", "load 1m"), ("system_cpu_count", "núcleos")],
    12, 44, 12, 8)

dash = {"title": "La Chacrita — Monitoreo", "uid": "lachacrita", "tags": ["lachacrita"], "timezone": "browser",
        "schemaVersion": 39, "version": 1, "refresh": "10s", "time": {"from": "now-30m", "to": "now"},
        "panels": panels}
out = Path(__file__).parent / "grafana/dashboards/lachacrita.json"
out.write_text(json.dumps(dash, indent=1, ensure_ascii=False), encoding="utf-8")
print(out, len(panels), "paneles")
