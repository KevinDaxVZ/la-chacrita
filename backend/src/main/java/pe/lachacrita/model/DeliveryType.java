package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum DeliveryType {
    PICKUP, DELIVERY, MEETUP;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static DeliveryType of(String value) {
        return valueOf(value.toUpperCase());
    }
}
