package pe.lachacrita.job;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mantenimiento dentro de la app (cron diario 03:30): borra códigos SMS y sesiones vencidas
 * para que esas tablas no crezcan sin límite. El backup y la limpieza del servidor van en scripts/ (crontab).
 */
@Component
public class MaintenanceJob {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceJob.class);

    private final JdbcTemplate jdbc;

    public MaintenanceJob(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public int purgeExpired() {
        Timestamp otpLimit = Timestamp.from(Instant.now().minus(Duration.ofDays(1)));
        Timestamp tokenLimit = Timestamp.from(Instant.now().minus(Duration.ofDays(7)));
        int otps = jdbc.update("delete from otp_codes where expires_at < ?", otpLimit);
        int tokens = jdbc.update("delete from user_tokens where expires_at < ?", tokenLimit);
        log.info("Mantenimiento diario: {} códigos SMS y {} sesiones vencidas eliminadas", otps, tokens);
        return otps + tokens;
    }
}
