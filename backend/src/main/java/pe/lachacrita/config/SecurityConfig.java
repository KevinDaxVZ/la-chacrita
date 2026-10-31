package pe.lachacrita.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import pe.lachacrita.security.JwtCookieFilter;

/**
 * Spring Security: sin sesión en el servidor (stateless), autenticación por JWT en cookie httpOnly
 * con SameSite=Lax (por eso no se usa token CSRF) y rutas públicas solo de lectura.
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
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/farms/me", "/farms/me/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/categories", "/base-products", "/search", "/farms", "/farms/*")
                    .permitAll()
                .requestMatchers("/auth/**", "/dev/**", "/media/**", "/health", "/error").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, e) -> json(res, 401, "No autenticado"))
                .accessDeniedHandler((req, res, e) -> json(res, 403, "No tienes permiso")))
            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void json(jakarta.servlet.http.HttpServletResponse res, int status, String detail)
            throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"detail\":\"" + detail + "\"}");
    }
}
