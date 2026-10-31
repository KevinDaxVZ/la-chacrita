package pe.lachacrita.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dao.OtpCodeDao;
import pe.lachacrita.dao.UserDao;
import pe.lachacrita.dao.UserTokenDao;
import pe.lachacrita.dto.AuthDto.OtpVerifyIn;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.model.OtpCode;
import pe.lachacrita.model.User;
import pe.lachacrita.model.UserToken;
import pe.lachacrita.security.TokenService;
import pe.lachacrita.service.AuthService;
import pe.lachacrita.service.SmsSender;
import pe.lachacrita.support.Phones;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger audit = LoggerFactory.getLogger("lachacrita.audit");
    private static final String REFRESH = "refresh";

    private final UserDao users;
    private final OtpCodeDao otps;
    private final UserTokenDao userTokens;
    private final TokenService tokens;
    private final SmsSender sms;
    private final AppProperties props;

    public AuthServiceImpl(UserDao users, OtpCodeDao otps, UserTokenDao userTokens, TokenService tokens,
                           SmsSender sms, AppProperties props) {
        this.users = users;
        this.otps = otps;
        this.userTokens = userTokens;
        this.tokens = tokens;
        this.sms = sms;
        this.props = props;
    }

    @Override
    @Transactional
    public void requestCode(String rawPhone) {
        String phone = phone(rawPhone);
        Instant now = Instant.now();
        if (otps.countByPhoneAndCreatedAtAfter(phone, now.minus(Duration.ofHours(1))) >= props.otpPerPhoneHour()) {
            throw ApiException.tooMany("Pediste muchos códigos. Espera una hora.");
        }
        otps.invalidateActive(phone, now);  // solo vale el último código
        String code = tokens.newOtpCode();
        otps.save(new OtpCode(phone, tokens.hashOtp(phone, code), now,
                now.plus(Duration.ofMinutes(props.otpMinutes()))));
        sms.send(phone, "Tu código de La Chacrita es " + code + ". Vence en " + props.otpMinutes()
                + " minutos. No lo compartas con nadie.");
    }

    /** noRollbackFor: los intentos fallidos se guardan aunque se responda con error. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public VerifyResult verify(OtpVerifyIn in) {
        String phone = phone(in.phone());
        Instant now = Instant.now();
        OtpCode otp = otps.findFirstByPhoneAndUsedAtIsNullOrderByIdDesc(phone)
                .filter(o -> o.getExpiresAt().isAfter(now))
                .orElseThrow(() -> ApiException.badRequest("El código venció. Pide uno nuevo."));
        otp.setAttempts(otp.getAttempts() + 1);
        if (otp.getAttempts() > props.otpMaxAttempts()) {
            otp.setUsedAt(now);
            throw ApiException.tooMany("Demasiados intentos. Pide un código nuevo.");
        }
        byte[] expected = otp.getCodeHash().getBytes(StandardCharsets.UTF_8);
        byte[] given = tokens.hashOtp(phone, in.code()).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expected, given)) {  // comparación en tiempo constante
            throw ApiException.badRequest("El código no es correcto. Revísalo e inténtalo otra vez.");
        }

        User user = users.findByPhone(phone).orElse(null);
        if (user == null) {
            if (StringUtils.isBlank(in.fullName())) {
                return new VerifyResult(null, true);
            }
            user = users.save(new User(phone, StringUtils.normalizeSpace(in.fullName())));
            audit.info("REGISTRO usuario={} celular={}", user.getId(), mask(phone));
        }
        if (!user.isActive()) {
            throw ApiException.forbidden("Cuenta desactivada");
        }
        otp.setUsedAt(now);
        audit.info("INGRESO usuario={} celular={}", user.getId(), mask(phone));
        return new VerifyResult(startSession(user), false);
    }

    @Override
    @Transactional
    public Optional<Session> refresh(String refreshToken) {
        return consume(refreshToken)
                .flatMap(row -> users.findById(row.getUserId()))
                .filter(User::isActive)
                .map(this::startSession);  // rotación: cada refresh entrega uno nuevo
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        consume(refreshToken);
    }

    private Optional<UserToken> consume(String token) {
        if (StringUtils.isBlank(token)) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        return userTokens.findByTokenHashAndPurpose(tokens.hashToken(token), REFRESH)
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .map(t -> {
                    t.setUsedAt(now);
                    return t;
                });
    }

    private Session startSession(User user) {
        String refresh = tokens.newOpaqueToken();
        userTokens.save(new UserToken(user.getId(), REFRESH, tokens.hashToken(refresh),
                Instant.now().plus(props.refreshTtl())));
        user.setLastLoginAt(Instant.now());
        users.save(user);
        return new Session(user, tokens.createAccessToken(user.getId(), user.getRole()), refresh);
    }

    private static String phone(String raw) {
        return Phones.normalize(StringUtils.defaultString(raw)).orElseThrow(() -> new ApiException(
                HttpStatus.UNPROCESSABLE_CONTENT, "Escribe tu celular de 9 dígitos (empieza con 9)"));
    }

    /** +51987654321 → +51987***321 (los logs no guardan el número completo). */
    private static String mask(String phone) {
        return phone.substring(0, 6) + "***" + phone.substring(phone.length() - 3);
    }
}
