package pe.lachacrita.monitoring;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import pe.lachacrita.model.OrderStatus;

/**
 * Métricas propias de La Chacrita para Prometheus/Grafana (además de las automáticas de JVM, HTTP y BD).
 * Se calculan con consultas cortas cada vez que Prometheus las lee (cada 15 s).
 */
@Component
public class BusinessMetrics implements MeterBinder {

    private final JdbcTemplate jdbc;

    public BusinessMetrics(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void bindTo(MeterRegistry registry) {
        for (OrderStatus status : OrderStatus.values()) {
            gauge(registry, "chacrita.pedidos", "Pedidos por estado", "estado", status.json(),
                    () -> count("select count(*) from orders where status = ?", status.name()));
        }
        // Si sube, el cron de vencimiento (OrderExpiryJob) dejó de funcionar
        gauge(registry, "chacrita.pedidos.vencidos.sin.procesar", "Pendientes que ya pasaron sus 24 h", null, null,
                () -> count("select count(*) from orders where status = 'PENDING' and expires_at < ?",
                        Timestamp.from(Instant.now().minusSeconds(2 * 3600))));
        gauge(registry, "chacrita.productos.sin.stock", "Productos activos sin stock", null, null,
                () -> count("select count(*) from products where is_active = true and stock <= 0"));
        gauge(registry, "chacrita.usuarios", "Usuarios activos registrados", null, null,
                () -> count("select count(*) from users where is_active = true"));
        gauge(registry, "chacrita.chacras", "Chacras registradas", null, null,
                () -> count("select count(*) from farms"));
        // Posible ataque de fuerza bruta: códigos SMS que llegaron al máximo de intentos en la última hora
        gauge(registry, "chacrita.otp.bloqueados.ultima.hora", "Códigos bloqueados por intentos", null, null,
                () -> count("select count(*) from otp_codes where attempts >= 5 and created_at > ?",
                        Timestamp.from(Instant.now().minusSeconds(3600))));
    }

    private void gauge(MeterRegistry registry, String name, String help, String tagKey, String tagValue,
            Supplier<Number> value) {
        Gauge.Builder<Supplier<Number>> b = Gauge.builder(name, value).description(help).strongReference(true);
        if (tagKey != null) {
            b.tag(tagKey, tagValue);
        }
        b.register(registry);
    }

    private double count(String sql, Object... args) {
        try {
            Long n = jdbc.queryForObject(sql, Long.class, args);
            return n == null ? 0 : n;
        } catch (RuntimeException e) {
            return Double.NaN; // BD caída: Grafana lo muestra como "sin dato" y salta la alerta de salud
        }
    }
}
