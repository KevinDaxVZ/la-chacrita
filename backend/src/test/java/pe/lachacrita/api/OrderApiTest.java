// Pruebas de integración de pedidos (JUnit 6 + MockMvc sobre H2).
package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class OrderApiTest extends ApiTestBase {


    double stockOf(long productId) {
        return jdbc.queryForObject("select stock from products where id = ?", Double.class, productId);
    }

    @Test
    void cicloCompleto_yElTelefonoSoloSeVeAlCoordinar() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of("variety", "huando")).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");

        Res o = buyer.post("/orders", order(p, "3"));
        assertThat(o.status()).as(o.body()).isEqualTo(201);
        assertThat((String) o.at("$.status")).isEqualTo("pending");
        assertThat(o.num("$.total")).isEqualTo(7.5);
        assertThat((List<String>) o.at("$.actions")).containsExactly("cancel");
        assertThat((Object) o.at("$.farm.phone")).isNull();
        assertThat((String) o.at("$.items[0].name")).isEqualTo("Naranja huando");

        Res fresh = farmer.get("/farms/me/orders?group=new");
        assertThat((List<Integer>) fresh.at("$[*].id")).containsExactly((int) o.id());
        assertThat((Object) fresh.at("$[0].buyer.phone")).isNull();
        assertThat(fresh.num("$[0].buyer.reputation.delivered")).isZero();
        assertThat((List<String>) fresh.at("$[0].actions")).containsExactlyInAnyOrder("confirm", "reject");

        Res confirmed = farmer.post("/orders/" + o.id() + "/confirm");
        assertThat((String) confirmed.at("$.status")).isEqualTo("confirmed");
        assertThat((String) confirmed.at("$.buyer.phone")).isEqualTo("+51911000001");  // ya pueden coordinar
        assertThat(stockOf(p)).isEqualTo(7.0);  // se descuenta al confirmar

        Res seen = buyer.get("/orders/" + o.id());
        assertThat((String) seen.at("$.farm.phone")).isEqualTo("+51987000001");
        assertThat((Object) seen.at("$.farm.pickup_lat")).isNotNull();

        assertThat((String) farmer.post("/orders/" + o.id() + "/ready").at("$.status")).isEqualTo("ready");
        Res delivered = farmer.post("/orders/" + o.id() + "/deliver");
        assertThat((String) delivered.at("$.status")).isEqualTo("delivered");
        assertThat((Boolean) delivered.at("$.can_review")).isTrue();
        assertThat((Object) buyer.get("/orders/" + o.id()).at("$.farm.phone")).isNull();  // terminado
        assertThat((List<String>) delivered.at("$.events[*].status"))
                .containsExactly("pending", "confirmed", "ready", "delivered");

        Res summary = farmer.get("/farms/me/summary");
        assertThat(summary.num("$.sales_month")).isEqualTo(7.5);
        assertThat(summary.num("$.orders_month")).isEqualTo(1);
    }

    @Test
    void alConfirmar_soloSePuedeBajarLaCantidad() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of("price", "2.50", "step", "0.5", "min_qty", "1")).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        Res o = buyer.post("/orders", order(p, "4"));
        long item = ((Number) o.at("$.items[0].id")).longValue();

        assertThat(farmer.post("/orders/" + o.id() + "/confirm", Map.of("quantities", Map.of(item, "5"))).status())
                .isEqualTo(400);
        Res r = farmer.post("/orders/" + o.id() + "/confirm", Map.of("quantities", Map.of(item, "3.5")));
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.num("$.total")).isEqualTo(8.75);
        assertThat(stockOf(p)).isEqualTo(6.5);
    }

    @Test
    void ultimoStock_dosPedidos_elSegundoNoSePuedeConfirmar() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of("stock", "1")).id();
        Client a = client();
        login(a, "911000001", "Lucía Ramos");
        Client b = client();
        login(b, "911000002", "Pedro Díaz");
        long first = a.post("/orders", order(p, "1")).id();
        long second = b.post("/orders", order(p, "1")).id();

        assertThat(farmer.post("/orders/" + first + "/confirm").status()).isEqualTo(200);
        Res r = farmer.post("/orders/" + second + "/confirm");
        assertThat(r.status()).isEqualTo(409);
        assertThat(stockOf(p)).isZero();
        // No quedó a medias: el segundo sigue pendiente y se puede rechazar
        assertThat((String) farmer.get("/orders/" + second).at("$.status")).isEqualTo("pending");
        assertThat((String) farmer.post("/orders/" + second + "/reject").at("$.cancel_reason")).isEqualTo("rejected");
    }

    @Test
    void cancelarDespuesDeConfirmar_devuelveStock_yNoVinoCuentaEnLaReputacion() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "3")).id();
        farmer.post("/orders/" + o + "/confirm");
        assertThat(buyer.post("/orders/" + o + "/cancel").status()).isEqualTo(409);  // el comprador ya no puede
        farmer.post("/orders/" + o + "/ready");
        Res r = farmer.post("/orders/" + o + "/no-show");
        assertThat((String) r.at("$.cancel_reason")).isEqualTo("no_show");
        assertThat(stockOf(p)).isEqualTo(10.0);

        long o2 = buyer.post("/orders", order(p, "1")).id();
        assertThat(farmer.get("/orders/" + o2).num("$.buyer.reputation.no_shows")).isEqualTo(1);
    }

    @Test
    void validaciones() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of("min_qty", "2", "step", "1")).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        assertThat(buyer.post("/orders", order(p, "1")).status()).isEqualTo(400);    // bajo el mínimo
        assertThat(buyer.post("/orders", order(p, "2.3")).status()).isEqualTo(400);  // no respeta el salto
        assertThat(buyer.post("/orders", order(p, "11")).status()).isEqualTo(400);   // más que el stock
        assertThat(buyer.post("/orders", order(p, "2", "delivery_type", "meetup")).status()).isEqualTo(400);
        assertThat(buyer.post("/orders", order(p, "2", "delivery_type", "delivery")).status())
                .isEqualTo(400);  // falta dirección
        Res ok = buyer.post("/orders", order(p, "2", "delivery_type", "delivery", "address", "Jr. Derecha 123"));
        assertThat(ok.status()).isEqualTo(201);
        assertThat(ok.num("$.total")).isEqualTo(10);  // 5 + 5 de envío
        assertThat(farmer.post("/orders", order(p, "2")).status()).isEqualTo(400);  // a sí mismo
        farmer.patch("/farms/me/products/" + p, Map.of("is_active", false));
        assertThat(buyer.post("/orders", order(p, "2")).status()).isEqualTo(400);  // pausado
    }

    @Test
    void compradorNuevo_maximoDosPedidosPendientes() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        assertThat(buyer.post("/orders", order(p, "1")).status()).isEqualTo(201);
        assertThat(buyer.post("/orders", order(p, "1")).status()).isEqualTo(201);
        assertThat(buyer.post("/orders", order(p, "1")).status()).isEqualTo(429);
    }

    @Test
    void unExtranoNoVeNiTocaPedidosAjenos() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "1")).id();
        Client stranger = client();
        login(stranger, "911000009", "Extraño Total");
        assertThat(stranger.get("/orders/" + o).status()).isEqualTo(404);
        assertThat(stranger.post("/orders/" + o + "/confirm").status()).isEqualTo(404);
        assertThat(buyer.post("/orders/" + o + "/confirm").status()).isEqualTo(403);  // el comprador no confirma
    }

    @Test
    void pendienteSinRespuesta_venceA_las24Horas() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "1")).id();
        jdbc.update("update orders set expires_at = ? where id = ?",
                Timestamp.from(Instant.now().minus(1, ChronoUnit.HOURS)), o);

        Res r = buyer.get("/orders/" + o);
        assertThat((String) r.at("$.status")).isEqualTo("cancelled");
        assertThat((String) r.at("$.cancel_reason")).isEqualTo("expired");
        assertThat((String) r.at("$.events[-1].by")).isEqualTo("system");
        assertThat(farmer.post("/orders/" + o + "/confirm").status()).isEqualTo(409);
    }

    @Test
    void reclamo_loVeElAdministrador_yLoResuelve() {
        Client farmer = client();
        makeFarm(farmer);
        long p = addProduct(farmer, "naranja", Map.of()).id();
        Client buyer = client();
        login(buyer, "911000001", "Lucía Ramos");
        long o = buyer.post("/orders", order(p, "1")).id();

        Res r = buyer.post("/orders/" + o + "/dispute", Map.of("reason", "Me llegaron naranjas golpeadas"));
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat((String) r.at("$.disputes[0].status")).isEqualTo("open");
        assertThat(buyer.post("/orders/" + o + "/dispute", Map.of("reason", "Otra vez lo mismo")).status())
                .isEqualTo(409);
        assertThat(farmer.get("/orders/" + o).at("$.disputes").toString()).contains("golpeadas");

        Client admin = client();
        login(admin, "999000000", "Admin Prueba");
        jdbc.update("update users set role = 'ADMIN' where phone = '+51999000000'");
        login(admin, "999000000", "Admin Prueba");  // nuevo token con el rol
        Res list = admin.get("/admin/disputes");
        assertThat((String) list.at("$[0].author_role")).isEqualTo("buyer");
        long id = ((Number) list.at("$[0].id")).longValue();
        Res resolved = admin.post("/admin/disputes/" + id + "/resolve", Map.of("resolution", "Se devolvió el dinero"));
        assertThat((String) resolved.at("$.status")).isEqualTo("resolved");
        assertThat((String) buyer.get("/orders/" + o).at("$.disputes[0].resolution")).isEqualTo("Se devolvió el dinero");
    }
}
