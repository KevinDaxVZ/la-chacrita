package pe.lachacrita.controller;

import static pe.lachacrita.security.JwtCookieFilter.ACCESS_COOKIE;
import static pe.lachacrita.security.JwtCookieFilter.REFRESH_COOKIE;

import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.service.AuthService.Session;

/**
 * Cookies de sesión httpOnly (JavaScript no puede leerlas) y SameSite=Lax.
 * El refresh solo viaja a /api/auth (la ruta que ve el navegador detrás de Next.js).
 */
@Component
public class SessionCookies {

    private static final String REFRESH_PATH = "/api/auth";

    private final AppProperties props;

    public SessionCookies(AppProperties props) {
        this.props = props;
    }

    public void set(HttpServletResponse response, Session session) {
        add(response, ACCESS_COOKIE, session.accessToken(), "/", props.accessTtl());
        add(response, REFRESH_COOKIE, session.refreshToken(), REFRESH_PATH, props.refreshTtl());
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS_COOKIE, "", "/", Duration.ZERO);
        add(response, REFRESH_COOKIE, "", REFRESH_PATH, Duration.ZERO);
    }

    private void add(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true).secure(props.cookieSecure()).sameSite("Lax").path(path).maxAge(maxAge).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
