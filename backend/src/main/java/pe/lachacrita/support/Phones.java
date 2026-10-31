package pe.lachacrita.support;

import java.util.Optional;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

/** Celulares peruanos en formato E.164 (+51 9XX XXX XXX). */
public final class Phones {

    private static final Pattern MOBILE = Pattern.compile("^9\\d{8}$");

    private Phones() {
    }

    /** Acepta "987 654 321", "+51 987654321" o "51987654321". Vacío si no es un celular válido. */
    public static Optional<String> normalize(String raw) {
        String digits = StringUtils.getDigits(raw);
        if (digits.startsWith("51") && digits.length() == 11) {
            digits = digits.substring(2);
        }
        return MOBILE.matcher(digits).matches() ? Optional.of("+51" + digits) : Optional.empty();
    }

    /** "Rosa María Quispe" → "Rosa Q." (lo que se muestra en público). */
    public static String shortName(String fullName) {
        String[] parts = StringUtils.split(fullName);
        if (parts.length < 2) {
            return fullName;
        }
        return parts[0] + " " + parts[parts.length - 1].charAt(0) + ".";
    }

    public static String firstName(String fullName) {
        return StringUtils.split(fullName)[0];
    }
}
