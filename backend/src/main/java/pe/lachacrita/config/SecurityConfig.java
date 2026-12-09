package pe.lachacrita.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import pe.lachacrita.security.JwtCookieFilter;

/**
 * Spring Security: sin sesión en el servidor (stateless), autenticación por JWT en cookie httpOnly
 * con SameSite=Lax (por eso no se usa token CSRF) y rutas públicas solo de lectura.
 * Monitoreo: /actuator/health e /info son públicos; las métricas solo se leen desde el mismo servidor.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtCookieFilter jwtCookieFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .httpBasic(basic -> basic.disable())
            .formLogin(form -> form.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Cabeceras de seguridad (OWASP): la API no se puede incrustar ni ejecutar como página
            .headers(h -> h
                .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                .referrerPolicy(r -> r.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/farms/me", "/farms/me/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/categories", "/base-products", "/search", "/farms", "/farms/*")
                    .permitAll()
                .requestMatchers("/auth/**", "/dev/**", "/media/**", "/health", "/error").permitAll()
                .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers("/actuator/**")
                    .access((authentication, ctx) -> new AuthorizationDecision(isLocal(ctx.getRequest())))
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> json(res, 401, "No autenticado"))
                .accessDeniedHandler((req, res, e) -> json(res, 403, "No tienes permiso")))
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /**
     * Prometheus corre en el mismo servidor: las métricas no se exponen a Internet.
     * Si la petición pasó por un proxy (Next.js o Nginx agregan X-Forwarded-For) viene de afuera.
     */
    static boolean isLocal(jakarta.servlet.http.HttpServletRequest req) {
        String ip = req.getRemoteAddr();
        boolean loopback = "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip);
        return loopback && req.getHeader("X-Forwarded-For") == null;
    }

    private static void json(jakarta.servlet.http.HttpServletResponse res, int status, String detail)
            throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"detail\":\"" + detail + "\"}");
    }
}
