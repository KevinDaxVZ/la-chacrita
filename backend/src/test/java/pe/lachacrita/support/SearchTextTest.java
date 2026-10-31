package pe.lachacrita.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** TDD: estas reglas se escribieron primero como pruebas (rojo) y luego se implementó SearchText (verde). */
class SearchTextTest {

    @Test
    void normalizaMayusculasTildesYSignos() {
        assertThat(SearchText.normalize("Naranja HUANDO, Piña")).isEqualTo("naranja huando pina");
        assertThat(SearchText.normalize("  Ají   amarillo ")).isEqualTo("aji amarillo");
        assertThat(SearchText.normalize(null)).isEmpty();
    }

    @Test
    void generaSingularesSimples() {
        assertThat(SearchText.variants("camotes")).contains("camote");
        assertThat(SearchText.variants("limones")).contains("limon");
        assertThat(SearchText.variants("maices")).contains("maiz");
        assertThat(SearchText.variants("pan")).containsExactly("pan");
    }

    @Test
    void buildQuitaRepetidosYNulos() {
        assertThat(SearchText.build("Palta", "aguacate", null, "Frutas", "palta")).isEqualTo("palta aguacate frutas");
    }

    @Test
    void coincideSinImportarMayusculasTildesNiPlural() {
        String text = SearchText.build("Naranja", "", "huando", "Cítricos");
        assertThat(SearchText.matches(text, "NARANJAS")).isTrue();
        assertThat(SearchText.matches(text, "naranja huando")).isTrue();
        assertThat(SearchText.matches(text, "citricos")).isTrue();
        assertThat(SearchText.matches(text, "limon")).isFalse();
    }
}
