package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Unidades de venta como se dicen en el mercado. */
public enum Unit {
    KG, UNIDAD, DOCENA, CIENTO, ATADO, JABA, SACO, ARROBA;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Unit of(String value) {
        return valueOf(value.toUpperCase());
    }
}
