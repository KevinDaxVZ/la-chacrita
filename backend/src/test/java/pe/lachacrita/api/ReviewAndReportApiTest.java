package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class ReviewAndReportApiTest extends ApiTestBase {

    record Deal(Client farmer, Client buyer, long orderId) {
    }

    /** Pedido entregado entre Rosa (agricultora) y Lucía (compradora). */
    Deal delivered() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "2")).id();
        farmer.post("/orders/" + o + "/confirm");
        farmer.post("/orders/" + o + "/deliver");
        return new Deal(farmer, buyer, o);
    }

    @Test
    void soloSeCalificaUnPedidoEntregado() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "2")).id();
        assertThat(buyer.post("/orders/" + o + "/review", Map.of("stars", 5)).status()).isEqualTo(409);
    }

    @Test
    void calificacionACiegas_sePublicaCuandoAmbosCalifican() {
        Deal d = delivered();
        Res r = d.buyer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 4, "comment", "Fresquitas"));
        assertThat(r.status()).isEqualTo(200);
        assertThat((Map<String, Object>) r.at("$.my_review"))
                .containsEntry("stars", 4).containsEntry("comment", "Fresquitas").containsEntry("published", false);
        assertThat((Boolean) r.at("$.can_review")).isFalse();
        assertThat(d.buyer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 5)).status())
                .isEqualTo(409);  // una sola vez

        Res seen = d.farmer().get("/orders/" + d.orderId());
        assertThat((Object) seen.at("$.their_review")).isNull();  // todavía a ciegas
        assertThat((Object) client().get("/farms/fundo-prueba").at("$.rating.average")).isNull();

        r = d.farmer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 5));
        assertThat(r.num("$.their_review.stars")).isEqualTo(4);
        Res farm = client().get("/farms/fundo-prueba");
        assertThat(farm.num("$.rating.average")).isEqualTo(4.0);
        assertThat(farm.num("$.rating.count")).isEqualTo(1);
        assertThat((String) farm.at("$.reviews[0].author")).isEqualTo("Lucía");
        assertThat((String) farm.at("$.reviews[0].comment")).isEqualTo("Fresquitas");

        Res rep = d.farmer().get("/orders/" + d.orderId());
        assertThat(rep.num("$.buyer.reputation.average")).isEqualTo(5.0);
        assertThat(rep.num("$.buyer.reputation.delivered")).isEqualTo(1);
    }

    @Test
    void sinRespuestaDelOtro_laResenaSePublicaSolaAlVencerElPlazo() {
        Deal d = delivered();
        d.buyer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 2));
        Timestamp past = Timestamp.from(Instant.now().minus(8, ChronoUnit.DAYS));
        jdbc.update("update orders set delivered_at = ? where id = ?", past, d.orderId());
        jdbc.update("update reviews set published_at = ? where order_id = ?", past, d.orderId());
        Res farm = client().get("/farms/fundo-prueba");
        assertThat(farm.num("$.rating.average")).isEqualTo(2.0);
        assertThat(farm.num("$.rating.count")).isEqualTo(1);
    }

    @Test
    void elAdministradorOcultaUnaResena() {
        Deal d = delivered();
        d.buyer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 1, "comment", "insulto"));
        d.farmer().post("/orders/" + d.orderId() + "/review", Map.of("stars", 5));
        Client admin = client();
        login(admin, "999000000", "Admin Prueba");
        assertThat(admin.get("/admin/reviews").status()).isEqualTo(403);
        jdbc.update("update users set role = 'ADMIN' where phone = '+51999000000'");
        login(admin, "999000000", "Admin Prueba");
        long reviewId = jdbc.queryForObject(
                "select id from reviews where order_id = ? and direction = 'TO_FARM'", Long.class, d.orderId());
        assertThat(admin.post("/admin/reviews/" + reviewId + "/hidden", Map.of("value", true)).status()).isEqualTo(200);
        assertThat((Object) client().get("/farms/fundo-prueba").at("$.rating.average")).isNull();
    }

    @Test
    void reporteGeneralEnExcel_conLosCuatroReportesClave() throws Exception {
        Deal d = delivered();
        Client admin = client();
        login(admin, "999000000", "Admin Prueba");
        jdbc.update("update users set role = 'ADMIN' where phone = '+51999000000'");
        login(admin, "999000000", "Admin Prueba");
        byte[] xlsx = admin.download("/admin/reports/general.xlsx");
        try (XSSFWorkbook book = new XSSFWorkbook(new ByteArrayInputStream(xlsx))) {
            assertThat(book.getNumberOfSheets()).isEqualTo(4);
            assertThat(book.getSheetName(0)).isEqualTo("Ventas por agricultor");
            assertThat(book.getSheet("Ventas por agricultor").getRow(1).getCell(0).getStringCellValue())
                    .isEqualTo("Fundo Prueba");
            assertThat(book.getSheet("Ventas por agricultor").getRow(1).getCell(3).getNumericCellValue())
                    .isEqualTo(5.0);
        }
        String csv = new String(d.farmer().download("/farms/me/reports/pedidos.csv"), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("pedido,fecha,comprador,estado").contains("Lucía R.").contains("Entregado");
    }
}
