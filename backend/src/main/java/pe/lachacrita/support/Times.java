package pe.lachacrita.support;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class Times {

    private Times() {
    }

    /** ISO-8601 en UTC con milisegundos ("2026-10-30T20:10:23.123Z"), o null. */
    public static String iso(Instant instant) {
        return instant == null ? null : instant.truncatedTo(ChronoUnit.MILLIS).toString();
    }
}
