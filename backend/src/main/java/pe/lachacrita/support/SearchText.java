// Búsqueda sin tildes ni mayúsculas con Apache Commons Lang y Guava.
package pe.lachacrita.support;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.apache.commons.lang3.StringUtils;

/**
 * Búsqueda sin mayúsculas, tildes ni plurales simples ("NARANJAS" = "naranja", "piña" = "pina").
 * Cada producto y chacra guarda un search_text normalizado; la consulta se normaliza igual y se busca con LIKE.
 */
public final class SearchText {

    private static final Splitter WORDS = Splitter.on(' ').omitEmptyStrings();

    private SearchText() {
    }

    /** "Naranja HUANDO, Piña" → "naranja huando pina" (Apache Commons Lang: stripAccents). */
    public static String normalize(String text) {
        if (StringUtils.isBlank(text)) {
            return "";
        }
        String plain = StringUtils.stripAccents(text).toLowerCase(Locale.ROOT);
        return StringUtils.normalizeSpace(plain.replaceAll("[^a-z0-9]+", " "));
    }

    public static List<String> words(String text) {
        return WORDS.splitToList(normalize(text));
    }

    /** La palabra y sus posibles singulares: camotes → camote, limones → limon, maices → maiz. */
    public static Set<String> variants(String word) {
        Set<String> out = new LinkedHashSet<>();
        out.add(word);
        if (word.length() > 3 && word.endsWith("s")) {
            out.add(word.substring(0, word.length() - 1));
        }
        if (word.length() > 4 && word.endsWith("es")) {
            out.add(word.substring(0, word.length() - 2));
        }
        if (word.length() > 4 && word.endsWith("ces")) {
            out.add(word.substring(0, word.length() - 3) + "z");
        }
        return out;
    }

    /** Texto de búsqueda sin palabras repetidas (Guava Joiner). */
    public static String build(String... parts) {
        String joined = Joiner.on(' ').skipNulls().join(Arrays.stream(parts).filter(Objects::nonNull).toList());
        return Joiner.on(' ').join(new LinkedHashSet<>(words(joined)));
    }

    /** ¿Cada palabra de la consulta (o un singular suyo) aparece en el texto? */
    public static boolean matches(String searchText, String query) {
        return words(query).stream()
                .filter(w -> w.length() > 1)
                .allMatch(w -> variants(w).stream().anyMatch(searchText::contains));
    }
}
