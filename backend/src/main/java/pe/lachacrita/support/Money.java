package pe.lachacrita.support;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {

    private Money() {
    }

    public static BigDecimal cents(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_EVEN);
    }

    /** "2.50" → "2.5"; "10.00" → "10" (para los mensajes). */
    public static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    /** ¿q es múltiplo de step? (cantidad mínima y saltos de venta) */
    public static boolean isMultiple(BigDecimal q, BigDecimal step) {
        return q.remainder(step).signum() == 0;
    }
}
