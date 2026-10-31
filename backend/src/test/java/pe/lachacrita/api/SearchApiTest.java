package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SearchApiTest extends ApiTestBase {

    @Test
    void buscaSinImportarMayusculasTildesNiPlural() {
        Client farmer = client();
        makeFarm(farmer);
        addProduct(farmer, "naranja", Map.of("variety", "huando"));
        for (String q : List.of("naranja", "NARANJA", "Naranja", "naranjas", "NARANJAS huando")) {
            Res r = client().get("/search?q=" + q.replace(" ", "+"));
            assertThat((List<?>) r.at("$.products")).as(q).hasSize(1);
            assertThat((String) r.at("$.products[0].name")).isEqualTo("Naranja huando");
        }
        assertThat((List<?>) client().get("/search?q=limon").at("$.products")).isEmpty();
    }

    @Test
    void sinonimos_yNombreDeLaChacra() {
        Client farmer = client();
        makeFarm(farmer);
        addProduct(farmer, "palta", Map.of());
        assertThat((String) client().get("/search?q=aguacate").at("$.products[0].name")).isEqualTo("Palta");
        Res byOwner = client().get("/search?q=quispe");
        assertThat((String) byOwner.at("$.farms[0].name")).isEqualTo("Fundo Prueba");
    }

    @Test
    void chacrasOrdenadasPorDistancia_sinRevelarUbicacionExacta() {
        Client near = client();
        makeFarm(near, "987000001", "Rosa Quispe", Map.of("name", "Cerca", "lat", -11.49, "lng", -77.20));
        addProduct(near, "naranja", Map.of());
        Client far = client();
        makeFarm(far, "987000002", "Juan Pérez", Map.of("name", "Lejos", "lat", -12.06, "lng", -75.20));
        addProduct(far, "naranja", Map.of());

        Res r = client().get("/farms?lat=-11.4953&lng=-77.2073");
        assertThat((List<String>) r.at("$[*].name")).containsExactly("Cerca", "Lejos");
        assertThat(r.num("$[0].distance_km")).isLessThan(1.5);
        assertThat(r.body()).doesNotContain("\"lat\"").doesNotContain("\"lng\"");
    }

    @Test
    void filtroPorCategoria() {
        Client farmer = client();
        makeFarm(farmer);
        addProduct(farmer, "palta", Map.of());
        assertThat((List<?>) client().get("/farms?category=citricos").at("$")).isEmpty();
        assertThat((List<?>) client().get("/farms?category=frutas").at("$")).hasSize(1);
        assertThat((List<?>) client().get("/search?category=citricos").at("$.products")).isEmpty();
    }
}
