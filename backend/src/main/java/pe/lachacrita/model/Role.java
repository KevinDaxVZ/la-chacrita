package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum Role {
    CUSTOMER, ADMIN;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
