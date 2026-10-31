package pe.lachacrita.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

class AuthApiTest extends ApiTestBase {

    @Test
    void celularNuevo_pideNombre_yLuegoCreaLaCuenta() {
        Client c = client();
        c.post("/auth/otp/request", Map.of("phone", "987 111 222"));
        String code = lastCode();
        Res r = c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", code));
        assertThat(r.status()).isEqualTo(200);
        assertThat((Boolean) r.at("$.needs_name")).isTrue();
        assertThat((Object) r.at("$.user")).isNull();

        r = c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", code, "full_name", "  Lucía   Ramos "));
        assertThat(r.status()).isEqualTo(200);
        assertThat((String) r.at("$.user.full_name")).isEqualTo("Lucía Ramos");
        assertThat((String) r.at("$.user.phone")).isEqualTo("+51987111222");
        assertThat(c.get("/auth/me").status()).isEqualTo(200);
    }

    @Test
    void codigoIncorrectoFalla_yElCorrectoSoloSirveUnaVez() {
        Client c = client();
        c.post("/auth/otp/request", Map.of("phone", "987111222"));
        String code = lastCode();
        String wrong = code.equals("000000") ? "111111" : "000000";
        assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", wrong, "full_name", "Ana Ruiz"))
                .status()).isEqualTo(400);
        assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", code, "full_name", "Ana Ruiz"))
                .status()).isEqualTo(200);
        assertThat(client().post("/auth/otp/verify", Map.of("phone", "987111222", "code", code)).status())
                .isEqualTo(400);
    }

    @Test
    void cincoIntentosFallidos_quemanElCodigo() {
        Client c = client();
        c.post("/auth/otp/request", Map.of("phone", "987111222"));
        String code = lastCode();
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i = 0; i < 5; i++) {
            assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", wrong)).status()).isEqualTo(400);
        }
        assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", wrong)).status()).isEqualTo(429);
        assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", code, "full_name", "Ana Ruiz"))
                .status()).isEqualTo(400);
    }

    @Test
    void soloValeElUltimoCodigo() {
        Client c = client();
        c.post("/auth/otp/request", Map.of("phone", "987111222"));
        String first = lastCode();
        c.post("/auth/otp/request", Map.of("phone", "987111222"));
        String second = lastCode();
        if (!first.equals(second)) {
            assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", first, "full_name", "Ana Ruiz"))
                    .status()).isEqualTo(400);
        }
        assertThat(c.post("/auth/otp/verify", Map.of("phone", "987111222", "code", second, "full_name", "Ana Ruiz"))
                .status()).isEqualTo(200);
    }

    @Test
    void celularInvalido_refrescoRotativo_yCerrarSesion() {
        Client c = client();
        assertThat(c.post("/auth/otp/request", Map.of("phone", "12345")).status()).isEqualTo(422);
        login(c, "987111222", "Ana Ruiz");

        // El refresh entrega un token nuevo y el anterior ya no sirve
        Client stolen = client();
        assertThat(c.post("/auth/refresh").status()).isEqualTo(200);
        assertThat(c.get("/auth/me").status()).isEqualTo(200);
        assertThat(stolen.post("/auth/refresh").status()).isEqualTo(401);

        assertThat(c.post("/auth/logout").status()).isEqualTo(200);
        assertThat(c.get("/auth/me").status()).isEqualTo(401);
        assertThat(c.post("/auth/refresh").status()).isEqualTo(401);
    }

    @Test
    void sinSesion_lasRutasPrivadasResponden401_yLasDeAdmin403() {
        assertThat(client().get("/orders").status()).isEqualTo(401);
        assertThat(client().get("/farms/me").status()).isEqualTo(401);
        Client c = client();
        login(c, "987111222", "Ana Ruiz");
        assertThat(c.get("/admin/reviews").status()).isEqualTo(403);
    }
}
