package cl.sonidovivo.usuarios.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** DTOs de administración de usuarios y perfil propio. */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    /**
     * Crear (POST) o editar (PUT) un usuario desde el panel de administración.
     * En la edición el RUN viene en la URL y la clave es opcional (vacía = mantener la actual).
     */
    public record UsuarioRequest(
            String run,
            @NotBlank(message = "El nombre es requerido.") @Size(max = 50, message = "Máximo 50 caracteres.") String nombre,
            @NotBlank(message = "Los apellidos son requeridos.") @Size(max = 100, message = "Máximo 100 caracteres.") String apellidos,
            @NotBlank(message = "El correo es requerido.") @Email(message = "Correo no válido.") @Size(max = 100) String correo,
            @Size(max = 10, message = "Debe tener entre 4 y 10 caracteres.") String clave,
            @Pattern(regexp = "^$|^\\+?[\\d\\s]{8,15}$", message = "Teléfono no válido.") String telefono,
            @NotBlank(message = "Selecciona región y comuna.") String region,
            @NotBlank(message = "Selecciona región y comuna.") String comuna,
            @NotBlank(message = "La dirección es requerida.") @Size(max = 300, message = "Máximo 300 caracteres.") String direccion,
            @NotBlank(message = "El tipo de usuario es requerido.") String tipoUsuario,
            Boolean activo,
            @Past(message = "La fecha de nacimiento debe ser anterior a hoy.") LocalDate fechaNacimiento) {
    }

    /** El usuario con sesión edita sus propios datos (no puede cambiar su rol ni su correo). */
    public record PerfilRequest(
            @NotBlank(message = "El nombre es requerido.") @Size(max = 50) String nombre,
            @NotBlank(message = "Los apellidos son requeridos.") @Size(max = 100) String apellidos,
            @Pattern(regexp = "^$|^\\+?[\\d\\s]{8,15}$", message = "Teléfono no válido.") String telefono,
            @NotBlank(message = "Selecciona región y comuna.") String region,
            @NotBlank(message = "Selecciona región y comuna.") String comuna,
            @NotBlank(message = "La dirección es requerida.") @Size(max = 300) String direccion,
            @Size(max = 10, message = "Debe tener entre 4 y 10 caracteres.") String clave) {
    }

    public record EstadoRequest(@NotNull(message = "Indica si el usuario queda activo.") Boolean activo) {
    }
}
