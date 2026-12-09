// Pruebas de monitoreo (métricas, salud, logs) y del mantenimiento automático (cron dentro de la app).
package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import pe.lachacrita.job.MaintenanceJob;

class MonitoringAndMaintenanceTest extends ApiTestBase {

    @Autowired MaintenanceJob maintenance;

    private String prometheus() throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get("/actuator/prometheus")).andReturn().getResponse()
                .getContentAsString();
    }

    @Test
    @DisplayName("Prometheus recibe las métricas de negocio, HTTP, JVM y del pool de BD")
    void metricas_deNegocioYDelSistema() throws Exception {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        buyer.post("/orders", order(p, "2"));

        String metrics = prometheus();
        assertThat(metrics).contains("chacrita_pedidos{").contains("estado=\"pending\"")
                .contains("chacrita_chacras").contains("chacrita_productos_sin_stock")
                .contains("chacrita_pedidos_vencidos_sin_procesar").contains("chacrita_otp_bloqueados_ultima_hora")
                .contains("http_server_requests_seconds").contains("jvm_memory_used_bytes")
                .contains("hikaricp_connections_active");
        assertThat(metrics).containsPattern("chacrita_pedidos\\{[^}]*estado=\"pending\"[^}]*\\} 1\\.0");
    }

    @Test
    @DisplayName("El indicador detecta pedidos vencidos que el cron no procesó")
    void metrica_pedidosVencidosSinProcesar() throws Exception {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long id = buyer.post("/orders", order(p, "2")).id();
        jdbc.update("update orders set expires_at = ? where id = ?",
                Timestamp.from(Instant.now().minus(5, ChronoUnit.HOURS)), id);
        assertThat(prometheus()).containsPattern("chacrita_pedidos_vencidos_sin_procesar\\{[^}]*\\} 1\\.0");
    }

    @Test
    @DisplayName("Salud: BD, disco y estados liveness/readiness")
    void salud_detallada() throws Exception {
        String health = mvc.perform(MockMvcRequestBuilders.get("/actuator/health")).andReturn().getResponse()
                .getContentAsString();
        assertThat(health).contains("\"db\"").contains("\"diskSpace\"").contains("\"livenessState\"")
                .contains("\"readinessState\"");
        assertThat(mvc.perform(MockMvcRequestBuilders.get("/actuator/health/liveness")).andReturn().getResponse()
                .getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Mantenimiento diario: borra códigos SMS y sesiones vencidas, conserva los vigentes")
    void mantenimiento_borraSoloLoVencido() {
        Client c = client();
        login(c, "911000001", "Lucía Ramos");  // deja 1 código usado vigente y 1 sesión vigente
        Timestamp old = Timestamp.from(Instant.now().minus(10, ChronoUnit.DAYS));
        jdbc.update("insert into otp_codes (phone, code_hash, attempts, created_at, expires_at) values"
                + " ('+51900000000', 'x', 0, ?, ?)", old, old);
        jdbc.update("insert into user_tokens (user_id, purpose, token_hash, expires_at)"
                + " values ((select id from users limit 1), 'refresh', 'viejo', ?)", old);
        int otpsBefore = jdbc.queryForObject("select count(*) from otp_codes", Integer.class);
        int tokensBefore = jdbc.queryForObject("select count(*) from user_tokens", Integer.class);

        assertThat(maintenance.purgeExpired()).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from otp_codes", Integer.class)).isEqualTo(otpsBefore - 1);
        assertThat(jdbc.queryForObject("select count(*) from user_tokens", Integer.class))
                .isEqualTo(tokensBefore - 1);
        assertThat(c.get("/auth/me").status()).isEqualTo(200);  // la sesión vigente sigue
    }
}
