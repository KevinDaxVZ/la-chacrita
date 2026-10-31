package pe.lachacrita.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import pe.lachacrita.config.AppProperties;
import pe.lachacrita.dao.OtpCodeDao;
import pe.lachacrita.dao.UserDao;
import pe.lachacrita.dao.UserTokenDao;
import pe.lachacrita.exception.ApiException;
import pe.lachacrita.model.OtpCode;
import pe.lachacrita.security.TokenService;
import pe.lachacrita.service.impl.AuthServiceImpl;

/** Prueba unitaria con Mockito: el servicio se prueba sin base de datos ni SMS reales. */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock UserDao users;
    @Mock OtpCodeDao otps;
    @Mock UserTokenDao userTokens;
    @Mock SmsSender sms;

    AuthServiceImpl auth;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties("clave-de-prueba-de-al-menos-32-caracteres", 15, 90, 10, 5, 5, 24,
                2, 14, 7, -11.4953, -77.2073, false, "target/media", "/api/media", false, false, "", "999000000");
        auth = new AuthServiceImpl(users, otps, userTokens, new TokenService(props), sms, props);
    }

    @Test
    void pedirCodigo_guardaSoloElHashYEnviaSmsConSeisDigitos() {
        auth.requestCode("987 654 321");

        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(sms).send(eq("+51987654321"), text.capture());
        assertThat(text.getValue()).containsPattern("\\b\\d{6}\\b").contains("No lo compartas");
        ArgumentCaptor<OtpCode> saved = ArgumentCaptor.forClass(OtpCode.class);
        verify(otps).save(saved.capture());
        assertThat(saved.getValue().getCodeHash()).hasSize(64).doesNotContainPattern("^\\d{6}$");
        verify(otps).invalidateActive(eq("+51987654321"), any(Instant.class));  // solo vale el último
    }

    @Test
    void celularInvalido_noEnviaNada() {
        assertThatThrownBy(() -> auth.requestCode("12345"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("9 dígitos");
        verify(sms, never()).send(anyString(), anyString());
    }

    @Test
    void masDeCincoCodigosPorHora_seBloquea() {
        when(otps.countByPhoneAndCreatedAtAfter(eq("+51987654321"), any())).thenReturn(5L);
        assertThatThrownBy(() -> auth.requestCode("987654321"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        verify(sms, never()).send(anyString(), anyString());
    }
}
