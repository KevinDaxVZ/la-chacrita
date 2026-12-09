// Pruebas de seguridad (OWASP Top 10): acceso, sesión/JWT, inyección, XSS, errores y cabeceras.
package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class SecurityApiTest extends ApiTestBase {

    @Value("${app.jwt-secret}") String realSecret;

    // ---------- A01 Control de acceso ----------

    @Test
    @DisplayName("Sin sesión no se entra a rutas privadas (401)")
    void sinSesion_rutasPrivadas_401() {
        Client anon = client();
        for (String path : List.of("/auth/me", "/orders", "/farms/me", "/farms/me/orders", "/admin/reviews")) {
            assertThat(anon.get(path).status()).as(path).isEqualTo(401);
        }
        assertThat(anon.post("/orders", Map.of()).status()).isEqualTo(401);
    }

    @Test
    @DisplayName("Un comprador no puede usar funciones de administrador (403)")
    void comprador_noEsAdmin_403() {
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        assertThat(buyer.get("/admin/reviews").status()).isEqualTo(403);
        assertThat(buyer.get("/admin/reports/general.xlsx").status()).isEqualTo(403);
        assertThat(buyer.post("/admin/products/1/hidden", Map.of("value", true)).status()).isEqualTo(403);
    }

    @Test
    @DisplayName("Nadie ve ni toca pedidos o productos ajenos (IDOR)")
    void pedidosYProductosAjenos_noSeVenNiSeTocan() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long orderId = buyer.post("/orders", order(p, "2")).id();

        Client intruder = client();
        makeFarm(intruder, "987000002", "Otro Agricultor", Map.of("name", "Fundo Intruso"));
        assertThat(intruder.get("/orders/" + orderId).status()).isIn(403, 404);
        assertThat(intruder.post("/orders/" + orderId + "/confirm").status()).isIn(403, 404);
        assertThat(intruder.patch("/farms/me/products/" + p, Map.of("price", "0.10")).status()).isIn(403, 404);
        assertThat(jdbc.queryForObject("select price from products where id = ?", Double.class, p)).isEqualTo(2.5);
        assertThat(jdbc.queryForObject("select status from orders where id = ?", String.class, orderId))
                .isEqualTo("PENDING");
    }

    // ---------- A07 Autenticación y sesión (JWT) ----------

    @Test
    @DisplayName("JWT alterado (rol cambiado a ADMIN) se rechaza")
    void jwtAlterado_seRechaza() throws Exception {
        String token = realAccessToken("911000001");
        String[] parts = token.split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("CUSTOMER", "ADMIN");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + parts[2];
        assertThat(withToken("/auth/me", token)).isEqualTo(200);
        assertThat(withToken("/admin/reviews", tampered)).isEqualTo(401);
        assertThat(withToken("/auth/me", tampered)).isEqualTo(401);
    }

    @Test
    @DisplayName("JWT firmado con otra clave, vencido o sin firma (alg=none) se rechaza")
    void jwtFalsificadoVencidoOSinFirma_seRechaza() throws Exception {
        String userId = String.valueOf(idOf(realAccessToken("911000001")));
        String otherKey = "clave-de-un-atacante-con-mas-de-32-caracteres!!";
        assertThat(withToken("/auth/me", jwt(otherKey, userId, "ADMIN", 600))).isEqualTo(401);
        assertThat(withToken("/auth/me", jwt(realSecret, userId, "CUSTOMER", -60))).isEqualTo(401);
        String header = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String body = Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":\"" + userId + "\",\"role\":\"ADMIN\",\"type\":\"access\"}").getBytes(StandardCharsets.UTF_8));
        assertThat(withToken("/auth/me", header + "." + body + ".")).isEqualTo(401);
        assertThat(withToken("/auth/me", "basura.no.jwt")).isEqualTo(401);
    }

    @Test
    @DisplayName("La cookie de sesión es httpOnly y SameSite (no la lee JavaScript)")
    void cookieDeSesion_httpOnlyYSameSite() throws Exception {
        MockHttpServletResponse res = verifyResponse("911000001");
        List<String> setCookies = res.getHeaders("Set-Cookie");
        String access = setCookies.stream().filter(h -> h.startsWith("access_token=")).findFirst().orElseThrow();
        assertThat(access).containsIgnoringCase("HttpOnly").containsIgnoringCase("SameSite=Lax");
    }

    @Test
    @DisplayName("El código SMS no se guarda en texto plano")
    void codigoSms_seGuardaComoHash() {
        client().post("/auth/otp/request", Map.of("phone", "911000001"));
        String code = lastCode();
        String stored = jdbc.queryForObject("select code_hash from otp_codes order by id desc limit 1", String.class);
        assertThat(stored).isNotEqualTo(code).doesNotContain(code).hasSize(64);
    }

    // ---------- A03 Inyección y XSS ----------

    @Test
    @DisplayName("Inyección SQL en el buscador no devuelve datos ni rompe tablas")
    void inyeccionSql_enBuscador_noAfecta() {
        Client farmer = client();
        makeFarm(farmer);
        addProduct(farmer, "naranja", Map.of());
        for (String attack : List.of("' OR '1'='1", "naranja'; DROP TABLE products; --",
                "1 UNION SELECT phone, full_name FROM users --")) {
            Res r = client().get("/search?q=" + java.net.URLEncoder.encode(attack, StandardCharsets.UTF_8));
            assertThat(r.status()).as(attack).isEqualTo(200);
            assertThat(r.body()).doesNotContain("+51");  // no se filtran teléfonos
        }
        assertThat(jdbc.queryForObject("select count(*) from products", Integer.class)).isEqualTo(1);
    }

    @Test
    @DisplayName("Inyección SQL en el login no da acceso")
    void inyeccionSql_enLogin_noDaAcceso() {
        Client c = client();
        Res r = c.post("/auth/otp/verify", Map.of("phone", "911000001' OR '1'='1", "code", "' OR '1'='1"));
        assertThat(r.status()).isIn(400, 422);
        assertThat(c.get("/auth/me").status()).isEqualTo(401);
    }

    @Test
    @DisplayName("XSS: un nombre con <script> se guarda como texto y la API responde JSON, no HTML")
    void xss_seGuardaComoTexto() throws Exception {
        String attack = "<script>alert(1)</script> Fundo";
        makeFarm(client(), "987000001", "Rosa Quispe", Map.of("name", attack));
        assertThat(jdbc.queryForObject("select name from farms", String.class)).isEqualTo(attack);
        MockHttpServletResponse res = mvc.perform(MockMvcRequestBuilders.get("/farms")).andReturn().getResponse();
        // Viaja como dato JSON (nunca como página HTML) y React lo pinta como texto: no se ejecuta
        assertThat(res.getContentType()).startsWith("application/json");
        assertThat(res.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
    }

    // ---------- A05 Configuración / A09 Errores ----------

    @Test
    @DisplayName("Los errores no muestran rastros internos (stack trace, SQL, clases Java)")
    void errores_noFiltranDetallesInternos() {
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        for (Res r : List.of(buyer.get("/orders/abc"), buyer.get("/orders/999999"),
                buyer.post("/orders", Map.of("items", "no-es-lista")), client().get("/no-existe"))) {
            assertThat(r.body()).doesNotContainIgnoringCase("exception").doesNotContain("at pe.lachacrita")
                    .doesNotContainIgnoringCase("select ").doesNotContainIgnoringCase("hibernate");
        }
    }

    @Test
    @DisplayName("JSON mal formado o demasiado grande se rechaza con un mensaje claro")
    void cuerposInvalidos_seRechazan() throws Exception {
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        int bad = mvc.perform(MockMvcRequestBuilders.post("/auth/otp/request")
                .contentType(MediaType.APPLICATION_JSON).content("{\"phone\": ")).andReturn().getResponse().getStatus();
        assertThat(bad).isEqualTo(422);
        String huge = "x".repeat(5000);
        assertThat(buyer.post("/orders", order(1, "1", "note", huge)).status()).isIn(404, 422);
    }

    @Test
    @DisplayName("Cabeceras de seguridad presentes en todas las respuestas")
    void cabecerasDeSeguridad() throws Exception {
        MockHttpServletResponse res = mvc.perform(MockMvcRequestBuilders.get("/categories")).andReturn().getResponse();
        assertThat(res.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(res.getHeader("X-Frame-Options")).isEqualTo("DENY");
        assertThat(res.getHeader("Content-Security-Policy")).contains("default-src 'none'");
        assertThat(res.getHeader("Cache-Control")).contains("no-store");
        assertThat(res.getHeader("X-Request-Id")).isNotBlank();
    }

    @Test
    @DisplayName("Monitoreo: /actuator/health es público; las métricas no salen por el proxy")
    void actuator_saludPublica_metricasSoloLocales() throws Exception {
        MockHttpServletResponse health = mvc.perform(MockMvcRequestBuilders.get("/actuator/health"))
                .andReturn().getResponse();
        assertThat(health.getStatus()).isEqualTo(200);
        assertThat(health.getContentAsString()).contains("\"status\":\"UP\"").contains("db");
        int local = mvc.perform(MockMvcRequestBuilders.get("/actuator/prometheus")).andReturn().getResponse()
                .getStatus();
        assertThat(local).isEqualTo(200);
        int viaProxy = mvc.perform(MockMvcRequestBuilders.get("/actuator/prometheus")
                .header("X-Forwarded-For", "200.48.1.10")).andReturn().getResponse().getStatus();
        assertThat(viaProxy).isIn(401, 403);
        int remote = mvc.perform(MockMvcRequestBuilders.get("/actuator/metrics")
                .with(r -> { r.setRemoteAddr("200.48.1.10"); return r; })).andReturn().getResponse().getStatus();
        assertThat(remote).isIn(401, 403);
    }

    // ---------- utilidades ----------

    private MockHttpServletResponse verifyResponse(String phone) throws Exception {
        mvc.perform(MockMvcRequestBuilders.post("/auth/otp/request").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + phone + "\"}"));
        return mvc.perform(MockMvcRequestBuilders.post("/auth/otp/verify").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"" + phone + "\",\"code\":\"" + lastCode() + "\",\"full_name\":\"Ana Ruiz\"}"))
                .andReturn().getResponse();
    }

    private String realAccessToken(String phone) throws Exception {
        Cookie c = verifyResponse(phone).getCookie("access_token");
        assertThat(c).isNotNull();
        return c.getValue();
    }

    private long idOf(String token) throws Exception {
        return Long.parseLong(SignedJWT.parse(token).getJWTClaimsSet().getSubject());
    }

    private int withToken(String path, String token) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(path).cookie(new Cookie("access_token", token)))
                .andReturn().getResponse().getStatus();
    }

    private static String jwt(String secret, String sub, String role, long secondsToLive) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder().subject(sub).claim("role", role).claim("type", "access")
                .issueTime(new Date()).expirationTime(Date.from(Instant.now().plusSeconds(secondsToLive))).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }
}
