package pe.lachacrita.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pe.lachacrita.model.Role;

/** Ingreso con celular + código y datos de la cuenta. */
public final class AuthDto {

    private AuthDto() {
    }

    public record OtpRequestIn(@NotBlank(message = "Escribe tu celular") String phone) {
    }

    public record OtpVerifyIn(
            @NotBlank(message = "Escribe tu celular") String phone,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "El código tiene 6 números") String code,
            @Size(min = 2, max = 120, message = "Escribe tu nombre completo") String fullName) {
    }

    public record UserOut(Long id, String phone, String fullName, String email, Role role, String district,
                          Double lat, Double lng, String farmSlug) {
    }

    /** needs_name = celular nuevo: falta el nombre para crear la cuenta. */
    public record OtpVerifyOut(UserOut user, boolean needsName) {
    }

    public record UserUpdate(
            @Size(min = 2, max = 120, message = "Escribe tu nombre completo") String fullName,
            @Email(message = "Ese correo no es válido") String email,
            @Size(max = 80) String district,
            @DecimalMin("-90") @DecimalMax("90") Double lat,
            @DecimalMin("-180") @DecimalMax("180") Double lng) {
    }

    public record Message(String detail) {
    }
}
