// Límite de intentos por minuto con Guava Cache (los contadores vencen solos).
package pe.lachacrita.security;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;
import pe.lachacrita.config.AppProperties;

/**
 * Límite de intentos por minuto (por IP) para pedir y verificar códigos.
 * Google Guava: caché en memoria cuyas entradas vencen solas al minuto.
 */
@Component
public class AttemptLimiter {

    private final Cache<String, AtomicInteger> counters = CacheBuilder.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(1))
            .maximumSize(50_000)
            .build();
    private final boolean enabled;

    public AttemptLimiter(AppProperties props) {
        this.enabled = props.rateLimitEnabled();
    }

    /** true si todavía puede intentar; false si pasó el límite en este minuto. */
    public boolean tryAcquire(String key, int perMinute) {
        if (!enabled) {
            return true;
        }
        try {
            return counters.get(key, AtomicInteger::new).incrementAndGet() <= perMinute;
        } catch (ExecutionException e) {
            return true;
        }
    }
}
