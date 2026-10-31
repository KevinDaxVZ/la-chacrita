package pe.lachacrita.model;

import com.fasterxml.jackson.annotation.JsonValue;

public enum DisputeStatus {
    OPEN, RESOLVED;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }
}
