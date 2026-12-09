# Guion de la exposición final — La Chacrita

**Tiempo:** 15 minutos como máximo (el profesor corta a los 20). **Empezar por la demo.**

## Antes de la clase (10 min antes)

Abrir una terminal en `proyecto_final/` y correr:

```bash
scripts/dev-db.sh start                 # PostgreSQL :5434
systemctl --user status lachacrita      # backend (jar) debe decir active (running)
#   si no está: scripts/desplegar.sh
scripts/dev.sh                          # frontend :3002 (el backend ya está como servicio)
scripts/monitoreo.sh start              # Prometheus :9090 y Grafana :3000
```

Pestañas abiertas en el navegador:

1. App: http://localhost:3002 (vista de celular con F12 → modo dispositivo)
2. Códigos SMS: http://localhost:3002/dev/mensajes
3. Grafana: http://localhost:3000 (panel “La Chacrita — Monitoreo”)
4. Prometheus: http://localhost:9090/alerts
5. Cobertura: `backend/target/site/jacoco/index.html`

En VS Code dejar abiertos: `SecurityApiTest.java`, `scripts/backup.sh`, `monitoreo/alertas.yml`, `backend/pom.xml`.

## Minuto a minuto

| Tiempo | Qué mostrar | Qué decir (idea) |
|---|---|---|
| 0:00 – 0:40 | Lámina 1 | “La Chacrita conecta agricultores con compradores (piloto con datos del valle de Huaral, pero sirve para cualquier zona), sin intermediarios y con pago contra entrega. Hoy muestro el sistema funcionando y cómo lo probé, desplegué, monitoreo y mantengo.” |
| 0:40 – 4:00 | **Demo en vivo** | Comprador 911 111 101 busca “naranjas” → agrega naranja huando → pide con recojo. Agricultora 900 000 001 → panel → confirma: el stock baja de 400. Mostrar Grafana: “Pedidos pendientes” sube y luego baja. |
| 4:00 – 5:00 | Láminas 2, 3 y 4 | Números del proyecto; “Cómo funciona” se pasa rápido porque ya se vio en la demo; capas MVC (vista, controlador, servicio, DAO, modelo) con el ejemplo del pedido. |
| 5:00 – 7:00 | Lámina 5 + terminal | Tres niveles de pruebas; la lámina dice dónde están (`backend/src/test/java/pe/lachacrita/`). Correr en vivo `cd backend && ./mvnw test -Dtest=SecurityApiTest` (≈ 20 s). Abrir el reporte de JaCoCo. “Prueba aprobada no es lo mismo que cobertura.” |
| 7:00 – 9:00 | Lámina 6 + VS Code | Abrir `SecurityApiTest.java`: el JWT alterado a ADMIN, la inyección SQL en el buscador. “Encontramos problemas reales y los corregimos”: Next.js vulnerable y métricas por el proxy. |
| 9:00 – 10:00 | Láminas 7 y 8 + terminal | Mapa de operación: Nginx → frontend y API (jar en systemd) → PostgreSQL; Prometheus mide, Grafana muestra, cron mantiene. `systemctl --user status lachacrita` y `ls -lh backend/target/lachacrita.jar`. “`scripts/desplegar.sh` compila, prueba y despliega; si no levanta, vuelve solo a la versión anterior.” |
| 10:00 – 12:00 | Láminas 9 y 10 + Grafana | Recorrer el panel: salud, negocio, rendimiento, JVM. Mostrar Prometheus `/alerts` (9 reglas). `tail -5 backend/logs/lachacrita.log` → niveles e id de petición. Contar el caso real del cron. |
| 12:00 – 14:00 | Láminas 11 y 12 + terminal | `crontab -l` y `tail backend/logs/mantenimiento.log` (corridas automáticas cada 5 min). Correr en vivo `scripts/backup.sh` y `scripts/restore.sh --verificar` (1 s cada uno). |
| 14:00 – 15:00 | Lámina 13 | Cierre y preguntas. |

**Si el tiempo se acaba:** saltar las láminas 3, 7 y 12 y quedarse con la demo, Grafana y el backup en vivo.

## Comandos de la demo (copiar y pegar)

```bash
cd ~/Desktop/UTP/"Curso Integrador I Sistemas Software"/proyecto_final
cd backend && ./mvnw test -Dtest=SecurityApiTest && cd ..
systemctl --user status lachacrita --no-pager | head -5
curl -s localhost:8080/actuator/health | jq .status
tail -5 backend/logs/lachacrita.log
crontab -l
tail -6 backend/logs/mantenimiento.log
scripts/backup.sh && scripts/restore.sh --verificar
```

## Preguntas probables

**¿Dónde están las pruebas automatizadas?**
`backend/src/test/java/pe/lachacrita/`: `api/` tiene las de integración (incluida `SecurityApiTest.java`) y `service/` y `support/` tienen las unitarias. Se corren con `./mvnw test`. Son 56.

**¿Qué librerías usaron para las pruebas de seguridad?**
JUnit 6 y MockMvc para los ataques automáticos (nimbus-jose-jwt para fabricar JWT falsos). SpotBugs con FindSecBugs como plugin de Maven en el `pom.xml`. El script `scripts/escaneo-dependencias.sh` consulta la base OSV. En el frontend, `pnpm audit`.

**¿Qué diferencia hay entre prueba aprobada y cobertura?**
La prueba aprobada dice que un comportamiento da el resultado esperado. La cobertura dice qué parte del código se ejecutó durante las pruebas. Tenemos 56/56 aprobadas y 74.8 % de líneas cubiertas; lo que más falta son ramas (58.7 %).

**¿Está desplegado? ¿Cómo lo puedo ver?**
Está desplegado como servicio en mi máquina Linux, igual que en un servidor: jar + systemd + PostgreSQL. Los archivos para un servidor con dominio están en `deploy/` (unidad systemd, Nginx con HTTPS, variables de entorno). El código está en GitHub: github.com/KevinDaxVZ/la-chacrita.

**¿Qué hace Maven en el despliegue?**
Descarga dependencias, compila, corre las pruebas (si fallan no se despliega), mide la cobertura y empaqueta `lachacrita.jar`, que incluye Tomcat. Se ejecuta con `java -jar`. Uso el Maven Wrapper (`./mvnw`), así que el servidor no necesita tener Maven instalado.

**¿Qué es Actuator, Prometheus y Grafana?**
Actuator expone la salud (`/actuator/health`) y las métricas de Spring Boot. Prometheus las lee cada 15 segundos, las guarda y evalúa las alertas. Grafana las muestra en el panel.

**¿Qué pasa si se cae la aplicación?**
systemd la reinicia a los 5 s (`Restart=on-failure`). Además, el healthcheck del cron la revisa cada 5 minutos, la reinicia y avisa, y Prometheus marca la alerta `APICaida`.

**¿Qué pasa si se pierde la base de datos?**
Se restaura el último backup con `scripts/restore.sh`, que primero valida el SHA-256. Se pierde como máximo un día (RPO 24 h) y el objetivo para volver a funcionar es 30 minutos (RTO). La restauración se prueba sola cada domingo.

**¿Qué es la regla 3-2-1?**
3 copias de los datos, en 2 medios distintos, y 1 fuera del servidor. Aquí son la base viva, `~/lachacrita-respaldos` y la segunda copia (nube opcional con rclone).

**¿Diferencia entre el cron del sistema y @Scheduled?**
El cron del SO corre scripts aunque la app esté apagada: backups, healthcheck, mantenimiento. `@Scheduled` corre dentro de la app, para tareas del negocio: vencer pedidos y limpiar códigos.

**¿Por qué desactivaron CSRF?**
La API no usa sesión de servidor. La cookie es httpOnly y SameSite=Lax, y todo cambio de datos llega como JSON, que un formulario de otro sitio no puede enviar. SpotBugs lo marcó y quedó documentado como riesgo aceptado.

**¿Dónde están los logs y qué niveles usan?**
`backend/logs/`: `lachacrita.log` (texto), `lachacrita.json` (estructurado), `errores.log` (solo ERROR), `auditoria.log` y `mantenimiento.log`. Uso ERROR para fallas del servidor, WARN para lentitud o riesgos, INFO para cada petición, y DEBUG apagado en producción.

**¿Qué pasa si el Excel tiene demasiados registros?**
Hoy los reportes son de cientos de filas y usan `XSSFWorkbook`, que trabaja en memoria. Para volúmenes grandes la mejora es cambiar a `SXSSFWorkbook` (streaming de Apache POI), que escribe por bloques. Si algo falla, el error queda en `errores.log` y el usuario recibe un mensaje claro.

**¿Dónde está el MVC y el DAO?**
`backend/src/main/java/pe/lachacrita/`: `controller/` (C), `model/` (M), `service/` (reglas), `dao/` (Spring Data JPA). La vista es `frontend/`.

## Cuentas de la demo

Se ingresa sin contraseña, con el celular y el código de 6 dígitos que sale en “Modo prueba” o en `/dev/mensajes`.

| Perfil | Celular |
|---|---|
| Agricultora (Fundo Santa Rosa, naranja huando, stock 400) | 900 000 001 |
| Comprador | 911 111 101 |
| Comprador nuevo | 955 123 456 |
| Administrador | 999 000 000 |
