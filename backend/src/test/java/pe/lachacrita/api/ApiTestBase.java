package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import pe.lachacrita.service.impl.DevOutboxSmsSender;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base de las pruebas de integración: levanta la app completa contra H2 (mismas migraciones Flyway)
 * y simula navegadores con su propio "frasco" de cookies (comprador, agricultor, administrador).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class ApiTestBase {

    static final Map<String, Object> FARM = Map.of("name", "Fundo Prueba", "district", "Huaral", "lat", -11.47,
            "lng", -77.19, "offers_pickup", true, "offers_delivery", true, "delivery_fee", "5",
            "delivery_radius_km", 15);

    @Autowired MockMvc mvc;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired DevOutboxSmsSender outbox;

    /** Cada prueba empieza con la base limpia y un catálogo mínimo. */
    @BeforeEach
    void cleanDatabase() {
        for (String table : List.of("disputes", "reviews", "order_events", "order_items", "orders", "products",
                "farms", "user_tokens", "otp_codes", "users", "base_products", "categories")) {
            jdbc.update("delete from " + table);
        }
        jdbc.update("insert into categories (name, slug, icon, sort) values ('Frutas', 'frutas', 'apple', 0),"
                + " ('Cítricos', 'citricos', 'citrus', 1)");
        jdbc.update("insert into base_products (name, slug, category_id, synonyms, default_unit) values"
                + " ('Naranja', 'naranja', (select id from categories where slug = 'citricos'), '', 'KG'),"
                + " ('Limón', 'limon', (select id from categories where slug = 'citricos'), '', 'KG'),"
                + " ('Palta', 'palta', (select id from categories where slug = 'frutas'), 'aguacate', 'KG')");
    }

    long baseId(String slug) {
        return jdbc.queryForObject("select id from base_products where slug = ?", Long.class, slug);
    }

    Client client() {
        return new Client();
    }

    /** Ingresa con celular y el código que quedó en la bandeja de SMS de desarrollo. */
    Res login(Client c, String phone, String name) {
        assertThat(c.post("/auth/otp/request", Map.of("phone", phone)).status()).isEqualTo(200);
        Res r = c.post("/auth/otp/verify", Map.of("phone", phone, "code", lastCode(), "full_name", name));
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        return r;
    }

    String lastCode() {
        return outbox.recent().get(0).code();
    }

    Res makeFarm(Client c, String phone, String owner, Map<String, Object> overrides) {
        login(c, phone, owner);
        Map<String, Object> body = new HashMap<>(FARM);
        body.putAll(overrides);
        Res r = c.post("/farms/me", body);
        assertThat(r.status()).as(r.body()).isEqualTo(201);
        return r;
    }

    Res makeFarm(Client c) {
        return makeFarm(c, "987000001", "Rosa Quispe", Map.of());
    }

    Res addProduct(Client c, String base, Map<String, Object> overrides) {
        Map<String, Object> body = new HashMap<>(Map.of("base_product_id", baseId(base), "price", "2.50",
                "unit", "kg", "stock", "10"));
        body.putAll(overrides);
        Res r = c.post("/farms/me/products", body);
        assertThat(r.status()).as(r.body()).isEqualTo(201);
        return r;
    }

    static Map<String, Object> order(long productId, String qty, Object... extra) {
        Map<String, Object> body = new LinkedHashMap<>(Map.of("farm", "fundo-prueba",
                "items", List.of(Map.of("product_id", productId, "quantity", qty)), "delivery_type", "pickup"));
        for (int i = 0; i < extra.length; i += 2) {
            body.put((String) extra[i], extra[i + 1]);
        }
        return body;
    }

    /** Respuesta HTTP con lectura de JSON por JsonPath ("$.items[0].name"). */
    record Res(int status, String body) {
        <T> T at(String path) {
            return JsonPath.read(body, path);
        }

        double num(String path) {
            return ((Number) at(path)).doubleValue();
        }

        long id() {
            return ((Number) at("$.id")).longValue();
        }
    }

    /** Un "navegador": guarda las cookies que manda el servidor y las reenvía. */
    class Client {
        private final Map<String, String> cookies = new HashMap<>();

        Res get(String path) {
            return call(MockMvcRequestBuilders.get(path));
        }

        Res post(String path, Object body) {
            MockHttpServletRequestBuilder req = MockMvcRequestBuilders.post(path);
            if (body != null) {
                req.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
            }
            return call(req);
        }

        Res post(String path) {
            return post(path, null);
        }

        Res patch(String path, Object body) {
            return call(MockMvcRequestBuilders.patch(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
        }

        byte[] download(String path) throws Exception {
            MockHttpServletRequestBuilder req = MockMvcRequestBuilders.get(path);
            cookies.forEach((k, v) -> req.cookie(new Cookie(k, v)));
            return mvc.perform(req).andReturn().getResponse().getContentAsByteArray();
        }

        private Res call(MockHttpServletRequestBuilder req) {
            cookies.forEach((k, v) -> req.cookie(new Cookie(k, v)));
            try {
                MvcResult result = mvc.perform(req).andReturn();
                for (String header : result.getResponse().getHeaders("Set-Cookie")) {
                    String pair = header.split(";", 2)[0];
                    String name = pair.substring(0, pair.indexOf('='));
                    String value = pair.substring(pair.indexOf('=') + 1);
                    if (value.isEmpty() || header.contains("Max-Age=0")) {
                        cookies.remove(name);
                    } else {
                        cookies.put(name, value);
                    }
                }
                return new Res(result.getResponse().getStatus(),
                        result.getResponse().getContentAsString(StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
