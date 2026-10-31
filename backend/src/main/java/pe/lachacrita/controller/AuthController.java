package pe.lachacrita.controller;

import static pe.lachacrita.security.JwtCookieFilter.REFRESH_COOKIE;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.lachacrita.dto.AuthDto.Message;
import pe.lachacrita.dto.AuthDto.OtpRequestIn;
import pe.lachacrita.dto.AuthDto.OtpVerifyIn;
import pe.lachacrita.dto.AuthDto.OtpVerifyOut;
import pe.lachacrita.dto.AuthDto.UserOut;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.model.User;
import pe.lachacrita.security.AttemptLimiter;
import pe.lachacrita.security.CurrentUser;
import pe.lachacrita.service.AccountService;
import pe.lachacrita.service.AuthService;
import pe.lachacrita.service.AuthService.Session;
import pe.lachacrita.service.AuthService.VerifyResult;

/** Controlador (MVC): recibe la petición, valida la entrada y delega en el servicio. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final String TOO_MANY = "Demasiados intentos. Espera un minuto e inténtalo otra vez.";

    private final AuthService auth;
    private final AccountService accounts;
    private final AttemptLimiter limiter;
    private final SessionCookies cookies;

    public AuthController(AuthService auth, AccountService accounts, AttemptLimiter limiter, SessionCookies cookies) {
        this.auth = auth;
        this.accounts = accounts;
        this.limiter = limiter;
        this.cookies = cookies;
    }

    @PostMapping("/otp/request")
    public Message requestCode(@Valid @RequestBody OtpRequestIn in, HttpServletRequest request) {
        if (!limiter.tryAcquire("otp-request:" + request.getRemoteAddr(), 5)) {
            throw ApiException.tooMany(TOO_MANY);
        }
        auth.requestCode(in.phone());
        return new Message("Te enviamos un código por SMS.");
    }

    @PostMapping("/otp/verify")
    public OtpVerifyOut verify(@Valid @RequestBody OtpVerifyIn in, HttpServletRequest request,
                               HttpServletResponse response) {
        if (!limiter.tryAcquire("otp-verify:" + request.getRemoteAddr(), 10)) {
            throw ApiException.tooMany(TOO_MANY);
        }
        VerifyResult result = auth.verify(in);
        if (result.needsName()) {
            return new OtpVerifyOut(null, true);
        }
        cookies.set(response, result.session());
        return new OtpVerifyOut(accounts.me(result.session().user()), false);
    }

    @PostMapping("/refresh")
    public UserOut refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                           HttpServletResponse response) {
        Session session = auth.refresh(refreshToken).orElse(null);
        if (session == null) {
            cookies.clear(response);
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sesión expirada");
        }
        cookies.set(response, session);
        return accounts.me(session.user());
    }

    @PostMapping("/logout")
    public Message logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
                          HttpServletResponse response) {
        auth.logout(refreshToken);
        cookies.clear(response);
        return new Message("Sesión cerrada");
    }

    @GetMapping("/me")
    public UserOut me(@CurrentUser User user) {
        return accounts.me(user);
    }
}
