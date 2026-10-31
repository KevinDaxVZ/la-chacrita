package pe.lachacrita.service;

import java.util.Optional;
import pe.lachacrita.dto.AuthDto.OtpVerifyIn;
import pe.lachacrita.model.User;

/** Ingreso con celular y código de 6 dígitos; sesión con access token corto y refresh rotativo. */
public interface AuthService {

    record Session(User user, String accessToken, String refreshToken) {
    }

    /** needsName = celular nuevo: el código sigue vigente hasta que la persona diga su nombre. */
    record VerifyResult(Session session, boolean needsName) {
    }

    void requestCode(String rawPhone);

    VerifyResult verify(OtpVerifyIn in);

    Optional<Session> refresh(String refreshToken);

    void logout(String refreshToken);
}
