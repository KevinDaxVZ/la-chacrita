package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum ReviewDirection {
    TO_FARM, TO_BUYER;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
