# Guion APF3: La Chacrita (Kevin Dax Victorio Zanabria)

> Lo que aprendí de la grabación: el profesor **corta por tiempo** (unos 15 min por grupo), quiere ver **la demo de TODAS las funciones**
> ("empiecen por la demo, para que no les falte tiempo") y **pide demostrar en vivo lo que dice la diapositiva**
> (al grupo 5 le pidió "equivócate tres veces" y no pudieron). Aquí solo se dice lo que la app hace de verdad.

## Antes de entrar (5 min antes)
1. Que estén corriendo: http://localhost:3002 (app) y http://localhost:8080/health (backend).
   Si no: `cd proyecto_final && scripts/dev.sh` y esperar ~20 s.
2. Abrir **dos ventanas**: una normal (comprador) y una **incógnito** (agricultora y luego administrador).
3. Pestañas listas: PPT, VS Code en `proyecto_final/backend`, GitHub (github.com/KevinDaxVZ/la-chacrita), terminal.
4. Cuentas: agricultora **900 000 001** (Fundo Santa Rosa) · comprador nuevo: **955 123 456** · admin **999 000 000**.
   El código SMS aparece en el recuadro "Modo prueba" del ingreso (o en /dev/mensajes).

## Estructura (≈ 13 min)

| Min | Qué | Dónde |
|---|---|---|
| 0:00 | Portada: qué es y qué problema resuelve | PPT 1 |
| 0:40 | **Demo completa** | navegador |
| 7:00 | Arquitectura (MVC, DAO, SOLID, seguridad) | PPT 3 |
| 8:30 | Recursos Java + TDD + GitHub | PPT 4 → VS Code → GitHub |
| 12:00 | Cierre | PPT 5 |

## 1. Apertura (40 s) — PPT 1
"Buenas noches, profesor. Presento el tercer avance de **La Chacrita**, un marketplace que conecta directamente al
agricultor con el comprador, sin intermediarios, con pago contra entrega. En este avance el sistema ya está
**construido en Java con Spring Boot**, con arquitectura MVC, patrón DAO, pruebas automáticas y control de versiones en
GitHub. Para aprovechar el tiempo empiezo por la demo."
(Si da tiempo, mostrar PPT 2 con los 8 requisitos en 15 s: "esto es lo que vamos a ver funcionando".)

## 2. Demo (6 min) — decir poco, hacer mucho

**Comprador (ventana normal)**
1. Inicio: "Las chacras salen **ordenadas por cercanía**; nunca mostramos la ubicación exacta, solo la distancia redondeada."
2. Buscar **NARANJAS** (mayúsculas y plural) → encuentra "Naranja". Buscar **aguacate** → encuentra **Palta**
   ("búsqueda sin tildes, plurales ni sinónimos: Apache Commons Lang").
3. Entrar a **Fundo Santa Rosa** → formas de entrega, reseñas → agregar **3 kilos de naranja** → *Ver mi pedido* →
   *Recojo en la chacra* → *Hacer pedido*.
4. Pide ingresar: celular **955 123 456** → código del recuadro "Modo prueba" → nombre → **pedido enviado (pendiente)**.
   - *Si quiere ver seguridad:* "el código vence en 10 minutos y a los 5 intentos fallidos se bloquea".

**Agricultora (ventana incógnito)**
5. Ingresar **900 000 001** → *Mi chacra* → pedido nuevo → **Confirmar**.
   "Al confirmar se **descuenta el stock en la base** de forma atómica; recién ahora ambos ven el teléfono para coordinar por WhatsApp."
6. *Ya está listo* → *Ya lo entregué*. (Mostrar "Mis productos": la naranja huando bajó de 400 a 397 kg.)

**Calificación a ciegas**
7. Comprador califica 5★ → "la agricultora no ve la nota hasta calificar también, o hasta 7 días: evita represalias".
8. Agricultora califica al comprador → se publican ambas.

**Reclamo y administración**
9. Comprador: *Reportar un problema* → "Una naranja vino golpeada" → queda **en revisión**.
10. Incógnito: *Cuenta → Cerrar sesión* → ingresar **999 000 000** → *Cuenta → Administración*:
    reclamos → escribir respuesta → **Marcar resuelto** (el comprador lo ve en su pedido).
11. **Descargar en Excel** el reporte general → abrir: 4 hojas (ventas por agricultor, productos más pedidos,
    calificación promedio, pedidos por estado) → "estos son los 4 reportes clave que prometí en el APF2, hechos con **Apache POI**".

(Si sobra tiempo: agricultora → *Publicar un producto* en menos de 1 minuto.)

## 3. Arquitectura (1.5 min) — PPT 3
"El frontend en Next.js es la **Vista**: solo muestra y llama a la API. El backend en Java tiene capas:
los **controladores** (Spring MVC) reciben la petición y validan; los **servicios** aplican las reglas
del negocio; la capa **DAO** con Spring Data JPA habla con **PostgreSQL**, y el esquema se versiona con **Flyway**.
**Spring Security** protege las rutas con un token JWT en una cookie httpOnly."

## 4. Recursos Java, TDD y GitHub (3 min) — PPT 4 + VS Code
Mostrar en VS Code (abrir de antemano):
- `controller/OrderController.java` → "solo recibe y delega; depende de la **interfaz** `OrderService` (inversión de dependencias)".
- `service/OrderActions.java` → "la máquina de estados es una **tabla inmutable de Guava**: agregar una acción no obliga a tocar el servicio (abierto/cerrado)".
- `dao/ProductDao.java` → `takeStock`: "`UPDATE ... WHERE stock >= cantidad`: si dos compran el último kilo, el segundo recibe un aviso y no queda stock negativo".
- `service/impl/ReportServiceImpl.java` → **POI** (Excel) y **Commons CSV**.
- `security/AttemptLimiter.java` → **Guava Cache** que vence sola al minuto: límite de intentos.
- `support/SearchText.java` → **Commons Lang** `stripAccents`.
- `resources/logback-spring.xml` → **Logback**: consola, archivo rotativo (10 MB, 30 días) y **auditoria.log** aparte.
- Terminal: `./mvnw test` → **38 pruebas en verde** (JUnit 6, Mockito, MockMvc con H2).
- GitHub: commits por avance y carpeta `entregables/` con APF2 y APF3.

## 5. Cierre (20 s) — PPT 5
"En resumen: el alcance comprometido está implementado y probado, con arquitectura por capas en Java, las cuatro
librerías del curso y todo versionado en GitHub. Para la Unidad 4 siguen las pruebas de seguridad, el despliegue con
Maven y el monitoreo. Muchas gracias, quedo atento a sus preguntas."

---

## Preguntas probables (respuestas cortas)

**¿Qué librería Java te aportó más valor y por qué?**
Apache POI: convierte los datos del sistema en reportes que el agricultor y el administrador abren en Excel sin
saber de sistemas; son los 4 reportes clave del APF2. (Segunda: Guava, por el límite de intentos sin otra infraestructura.)

**¿Qué pasa si el Excel tiene demasiados registros o falla?**
Una hoja de Excel admite 1 048 576 filas; hoy el reporte es por chacra. Si crece, se filtra por fechas y se usa
`SXSSFWorkbook` (POI en modo streaming, poca memoria). Si falla la generación, la excepción la captura el
`GlobalExceptionHandler` y responde un mensaje claro; los datos ya entran validados (Bean Validation y restricciones `CHECK` en la base).

**¿Qué pasa si dos compradores piden el último kilo?**
Ambos pueden pedir, pero al **confirmar** el stock se descuenta con un UPDATE condicional dentro de una transacción.
El segundo recibe "ya no tienes stock suficiente" y su pedido sigue pendiente, sin quedar a medias. Hay una prueba
automática para eso (`ultimoStock_dosPedidos_elSegundoNoSePuedeConfirmar`).

**¿Qué pasa si me equivoco de código? (puede pedir demostrarlo)**
Cada error dice "el código no es correcto"; al 6.º intento responde "Demasiados intentos. Pide un código nuevo" y el
código queda inutilizado. Además: máximo 5 códigos por hora por celular y 5 pedidos de código por minuto por IP
(caché de Guava). El código se guarda como HMAC, nunca en texto.
*Para demostrarlo:* ingresar con 911 111 101 y poner 000000 seis veces.

**¿Por qué no hay contraseña?**
El público son agricultores con poca experiencia digital; el celular ya es su identidad. Código de 6 dígitos que vence
en 10 minutos + sesión de 15 minutos con renovación automática (refresh rotativo: si alguien roba un refresh viejo, ya no sirve).

**¿Y si el agricultor no responde?**
A las 24 horas el pedido se cancela solo: una tarea programada (cron cada hora, `OrderExpiryJob`) y también al consultarlo.

**¿Un comprador puede hacer muchos pedidos falsos?**
Un comprador nuevo (sin entregas) tiene máximo 2 pedidos pendientes. Y el agricultor ve su reputación: entregas y veces que "no vino".

**¿Por qué el teléfono no se ve desde el inicio?**
Privacidad: solo se muestra con el pedido confirmado o listo, que es cuando necesitan coordinar.

**¿Se puede borrar una chacra, producto o reseña?**
No se borra: el administrador los **oculta** (borrado lógico), así no se pierde el historial de pedidos y se respeta la
integridad referencial (las claves foráneas lo impedirían).

**¿Dónde aplicas cada principio SOLID?**
- S: `OrderController` recibe, `OrderServiceImpl` decide, `OrderDao` persiste.
- O: `OrderActions` es una tabla; una acción nueva es una fila más.
- L: cualquier `SmsSender` (hoy `DevOutboxSmsSender`, mañana Twilio) funciona igual.
- I: interfaces pequeñas: `SmsSender` y `MediaStorage` tienen un método cada una.
- D: los controladores reciben interfaces por constructor y Spring inyecta la implementación.

**¿Cómo aplicaste TDD?**
Las reglas se escribieron primero como pruebas (rojo), luego el código (verde) y después se refactorizó: por ejemplo,
`SearchTextTest` (NARANJAS = naranja, piña = pina). Son 38 pruebas: unitarias, con Mockito (`AuthServiceImplTest`
simula el SMS) y de integración con MockMvc sobre H2 usando las mismas migraciones Flyway.

**¿Por qué el frontend no es Java?**
Es la **Vista** del MVC y solo consume la API REST; toda la lógica, la seguridad y los datos están en Java. Así la
misma API servirá a la futura app Android (alternativa 1 del APF2).

**¿Por qué cambiaste el prototipo del APF2?**
En el APF2 el backend era Java puro y los datos en memoria; en la WBS estaba planificado pasar a Spring Boot con base
relacional en la Unidad 3. Eso es lo que se hizo.

**¿Cómo calculas la cercanía?**
Con la fórmula de Haversine sobre latitud y longitud. Se muestra la distancia redondeada (por ejemplo 3.3 km);
las coordenadas exactas de la chacra nunca salen de la API.

**¿Dónde están los logs?**
`backend/logs/lachacrita.log` (rotativo) y `backend/logs/auditoria.log`: ingresos (con el celular enmascarado),
cambios de estado de pedidos, reclamos y acciones del administrador.

**¿El repositorio es público?**
Es privado por seguridad; lo muestro aquí y puedo invitarlo como colaborador.

**¿Cómo se paga?**
Contra entrega, como se definió en el alcance; la pasarela de pago en línea quedó fuera de alcance.
