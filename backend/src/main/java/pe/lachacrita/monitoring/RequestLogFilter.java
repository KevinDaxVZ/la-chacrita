package pe.lachacrita.monitoring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Log de cada petición: método, ruta, código y tiempo. Nivel según el resultado:
 * INFO normal · WARN si es lenta (app.slow-request-ms) · ERROR si el servidor falló (5xx).
 * El id de petición (X-Request-Id) va en todas las líneas de log de esa petición para rastrearla.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("lachacrita.http");

    private final long slowMs;

    public RequestLogFilter(@Value("${app.slow-request-ms:800}") long slowMs) {
        this.slowMs = slowMs;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String requestId = UUID.randomUUID().toString().substring(0, 8);
        MDC.put("requestId", requestId);
        res.setHeader("X-Request-Id", requestId);
        long start = System.nanoTime();
        try {
            chain.doFilter(req, res);
        } finally {
            long ms = (System.nanoTime() - start) / 1_000_000;
            int status = res.getStatus();
            String line = "{} {} -> {} en {} ms";
            if (status >= 500) {
                log.error(line, req.getMethod(), req.getRequestURI(), status, ms);
            } else if (ms >= slowMs) {
                log.warn(line + " (lenta)", req.getMethod(), req.getRequestURI(), status, ms);
            } else {
                log.info(line, req.getMethod(), req.getRequestURI(), status, ms);
            }
            MDC.remove("requestId");
        }
    }

    /** Las lecturas de Prometheus (cada 15 s) no ensucian el log. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        String uri = req.getRequestURI();
        return uri.startsWith("/actuator/prometheus") || uri.startsWith("/dev/outbox");
    }
}
