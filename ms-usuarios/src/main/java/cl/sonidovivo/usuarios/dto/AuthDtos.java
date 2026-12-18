package cl.sonidovivo.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** DTOs del flujo de autenticación. */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El correo es requerido.") @Email(message = "Correo no válido.") String correo,
            @NotBlank(message = "La contraseña es requerida.") String clave) {
    }

    public record RefreshRequest(@NotBlank(message = "El refresh token es requerido.") String refreshToken) {
    }

    /** Registro público: siempre crea un usuario con rol Cliente. */
    public record RegistroRequest(
            @NotBlank(message = "El RUN es requerido.") String run,
            @NotBlank(message = "El nombre es requerido.") @Size(max = 50, message = "Máximo 50 caracteres.") String nombre,
            @NotBlank(message = "Los apellidos son requeridos.") @Size(max = 100, message = "Máximo 100 caracteres.") String apellidos,
            @NotBlank(message = "El correo es requerido.") @Email(message = "Correo no válido.") @Size(max = 100) String correo,
            @NotBlank(message = "La contraseña es requerida.") @Size(min = 4, max = 10, message = "Debe tener entre 4 y 10 caracteres.") String clave,
            @Pattern(regexp = "^$|^\\+?[\\d\\s]{8,15}$", message = "Teléfono no válido.") String telefono,
            @NotBlank(message = "Selecciona región y comuna.") String region,
            @NotBlank(message = "Selecciona región y comuna.") String comuna,
            @NotBlank(message = "La dirección es requerida.") @Size(max = 300, message = "Máximo 300 caracteres.") String direccion,
            @Past(message = "La fecha de nacimiento debe ser anterior a hoy.") LocalDate fechaNacimiento) {
    }

    /**
     * Respuesta de login/registro/refresh.
     * accessToken: dura pocos minutos y se envía en cada petición.
     * refreshToken: valor aleatorio (no JWT) de un solo uso, dura 7 días y solo sirve para pedir un par nuevo.
     */
    public record AuthResponse(String accessToken, String refreshToken, String tipo, long expiraEnSegundos,
                               UsuarioDTO usuario) {
    }
}
