package pe.lachacrita.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Reglas de negocio y seguridad configurables (application.properties, prefijo "app"). */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String jwtSecret,
        int accessTokenMinutes,
        int refreshTokenDays,
        int otpMinutes,
        int otpMaxAttempts,
        int otpPerPhoneHour,
        int orderPendingHours,
        int newBuyerMaxPending,
        int reviewDays,
        int reviewBlindDays,
        double defaultLat,
        double defaultLng,
        boolean cookieSecure,
        String mediaDir,
        String mediaUrl,
        boolean rateLimitEnabled,
        boolean seedDemo,
        String seedPhotosDir,
        String adminPhone) {

    public Duration accessTtl() {
        return Duration.ofMinutes(accessTokenMinutes);
    }

    public Duration refreshTtl() {
        return Duration.ofDays(refreshTokenDays);
    }
}
