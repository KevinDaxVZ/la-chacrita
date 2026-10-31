package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum OrderStatus {
    PENDING, CONFIRMED, READY, DELIVERED, CANCELLED;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
