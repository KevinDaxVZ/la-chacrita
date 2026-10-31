package pe.lachacrita.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PhonesAndGeoTest {

    @Test
    void normalizaCelularesPeruanos() {
        assertThat(Phones.normalize("987 654 321")).contains("+51987654321");
        assertThat(Phones.normalize("+51 987654321")).contains("+51987654321");
        assertThat(Phones.normalize("51987654321")).contains("+51987654321");
        assertThat(Phones.normalize("812345678")).isEmpty();  // no empieza con 9
        assertThat(Phones.normalize("98765")).isEmpty();
    }

    @Test
    void nombrePublicoSoloConInicialDelApellido() {
        assertThat(Phones.shortName("Rosa María Quispe Huamán")).isEqualTo("Rosa H.");
        assertThat(Phones.shortName("Rosa")).isEqualTo("Rosa");
    }

    @Test
    void distanciaRedondeadaParaNoRevelarLaUbicacion() {
        double km = Geo.distanceKm(-11.4953, -77.2073, -11.4705, -77.1912);
        assertThat(km).isBetween(3.0, 3.5);
        assertThat(Geo.roundedKm(3.2649)).isEqualTo(3.3);
        assertThat(Geo.roundedKm(27.6)).isEqualTo(28.0);
    }
}
