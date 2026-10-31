package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum CancelReason {
    REJECTED,  // el agricultor no aceptó
    BUYER,     // el comprador canceló
    FARMER,    // el agricultor canceló después de confirmar
    EXPIRED,   // nadie respondió a tiempo
    NO_SHOW;   // el comprador no vino / no recibió

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
