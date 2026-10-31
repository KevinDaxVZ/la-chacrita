package pe.lachacrita.security;

import com.google.common.hash.Hashing;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import org.springframework.stereotype.Service;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.model.Role;

/**
 * Criptografía de la sesión: JWT de acceso (15 min, firmado HS256), tokens opacos de refresh
 * y el HMAC de los códigos SMS. Los hashes usan Google Guava (Hashing).
 */
@Service
public class TokenService {

    public record AccessClaims(long userId, Role role) {
    }

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppProperties props;
    private final byte[] secret;

    public TokenService(AppProperties props) {
        this.props = props;
        this.secret = props.jwtSecret().getBytes(StandardCharsets.UTF_8);
    }

    public String createAccessToken(long userId, Role role) {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(String.valueOf(userId))
                .claim("role", role.name())
                .claim("type", "access")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(props.accessTtl())))
                .build();
        try {
            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(new MACSigner(secret));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("No se pudo firmar el token", e);
        }
    }

    /** Vacío si el token es inválido, está vencido o no es de acceso. */
    public Optional<AccessClaims> parseAccessToken(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!jwt.verify(new MACVerifier(secret))) {
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date exp = claims.getExpirationTime();
            if (exp == null || exp.before(new Date()) || !"access".equals(claims.getStringClaim("type"))) {
                return Optional.empty();
            }
            Role role = Role.valueOf(claims.getStringClaim("role"));
            return Optional.of(new AccessClaims(Long.parseLong(claims.getSubject()), role));
        } catch (ParseException | JOSEException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Token aleatorio para enviar en la cookie; en la base solo se guarda su hash. */
    public String newOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hashToken(String token) {
        return Hashing.sha256().hashString(token, StandardCharsets.UTF_8).toString();
    }

    public String newOtpCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    /** HMAC con la clave secreta: un volcado de la base no permite probar el millón de códigos sin la clave. */
    public String hashOtp(String phone, String code) {
        return Hashing.hmacSha256(secret).hashString(phone + ":" + code, StandardCharsets.UTF_8).toString();
    }
}
