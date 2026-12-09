# La Chacrita

Marketplace web (pensado para el celular) que conecta **agricultores** con **compradores**, sin intermediarios.
Pago contra entrega. Proyecto del curso **Curso Integrador I: Sistemas Software** (UTP, 2026-2), Kevin Dax Victorio Zanabria.

## Arquitectura (MVC por capas)

```
Navegador ──► Frontend Next.js (Vista) ──/api──► Backend Spring Boot (Java 21)
                                                  ├─ controller/   Controladores REST (C de MVC)
                                                  ├─ service/      Interfaces + impl/ (reglas de negocio)
                                                  ├─ dao/          Spring Data JPA (patrón DAO)
                                                  ├─ model/        Entidades JPA (M de MVC)
                                                  ├─ security/     Spring Security + JWT en cookie httpOnly + código SMS
                                                  └─ resources/db/migration  Flyway ──► PostgreSQL
```

| Principio / recurso | Dónde se ve |
|---|---|
| **MVC** | `controller/` recibe y delega, `service/` decide, `model/` + `dao/` persisten; la vista es `frontend/` |
| **DAO** | `dao/*Dao.java` (JpaRepository + JPQL, p. ej. `ProductDao.takeStock`) |
| **SOLID** | controladores dependen de interfaces (`OrderService`), `SmsSender`/`MediaStorage` intercambiables, `OrderActions` abierto/cerrado |
| **TDD** | 56 pruebas: JUnit 6 + Mockito + MockMvc (H2), `./mvnw test`; cobertura JaCoCo |
| **Google Guava** | `AttemptLimiter` (caché con expiración), `DevOutboxSmsSender` (EvictingQueue), `OrderActions` (ImmutableMap), `TokenService` (Hashing) |
| **Apache POI** | `ReportServiceImpl`: reportes Excel (ventas por agricultor, productos más pedidos, calificación, estados) |
| **Apache Commons** | Lang3 (`StringUtils.stripAccents`, búsqueda sin tildes) y CSV (exportación de pedidos) |
| **Logback** | `logback-spring.xml`: consola, archivo rotativo, JSON estructurado, `errores.log` y `auditoria.log` |
| **Git / GitHub** | historial por avance; entregables en `entregables/` |

## Cómo correrlo

Requisitos: JDK 21+, PostgreSQL 16+ (binarios), Node 22 + pnpm.

```bash
scripts/dev.sh        # PostgreSQL :5434 + backend :8080 + frontend :3002
# o por partes:
scripts/dev-db.sh start
cd backend && ./mvnw spring-boot:run          # crea el esquema (Flyway) y carga datos demo
cd frontend && pnpm install && pnpm dev --port 3002
cd backend && ./mvnw test                      # pruebas
```

- App: http://localhost:3002 · Códigos SMS de prueba: http://localhost:3002/dev/mensajes
- Agricultora demo: **900 000 001** (Fundo Santa Rosa) · Comprador demo: **911 111 101** · Administrador: **999 000 000**

## Pruebas, seguridad, despliegue, monitoreo y mantenimiento

| Tema | Comando / ruta |
|---|---|
| Pruebas (56) + cobertura | `cd backend && ./mvnw verify` → `target/site/jacoco/index.html` |
| Pruebas de seguridad (OWASP) | `SecurityApiTest` (14 casos: acceso, JWT, inyección SQL, XSS, errores, cabeceras) |
| Análisis estático (SAST) | `./mvnw compile spotbugs:check` (SpotBugs + FindSecBugs) |
| Vulnerabilidades en librerías (SCA) | `scripts/escaneo-dependencias.sh` → `target/seguridad/dependencias.md` |
| Prueba de carga | `scripts/prueba-carga.sh` (ApacheBench, 20 usuarios) |
| Despliegue con Maven | `scripts/desplegar.sh` → `target/lachacrita.jar` + servicio systemd `lachacrita` (rollback automático) |
| Producción | `deploy/lachacrita.service`, `deploy/nginx-lachacrita.conf`, `application-prod.properties` |
| Monitoreo | `/actuator/health`, `/actuator/prometheus`; `scripts/monitoreo.sh start` → Prometheus :9090 + Grafana :3000 |
| Alertas | `monitoreo/alertas.yml` (API caída, 5xx, latencia, memoria, BD, disco, cron, fuerza bruta) |
| Backups | `scripts/backup.sh` (pg_dump + fotos, SHA-256, 14 diarios + 8 semanales, copia 3-2-1) |
| Restauración | `scripts/restore.sh --verificar` (prueba en base temporal) · `scripts/restore.sh archivo.dump` |
| Salud y mantenimiento | `scripts/healthcheck.sh` (cada 5 min) · `scripts/mantenimiento-semanal.sh` (VACUUM, logs) |
| Cron | `scripts/instalar-cron.sh` · jobs en la app: `OrderExpiryJob` (cada hora) y `MaintenanceJob` (03:30) |
| Integración continua | `.github/workflows/ci.yml` (pruebas + SpotBugs en cada push) |

## Entregables

- `entregables/APF2/`: documento, PPT y prototipo inicial en Java puro (semana 8).
- `entregables/APF3/`: arquitectura, recursos Java, control de versiones e implementación (semana 12).
- `entregables/FINAL/`: pruebas, seguridad, despliegue, monitoreo y mantenimiento (semana 18).
