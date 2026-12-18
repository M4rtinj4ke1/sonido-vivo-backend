package cl.sonidovivo.usuarios.dto;

import cl.sonidovivo.usuarios.model.Usuario;

/** Lo que la API devuelve de un usuario. Nunca incluye la contraseña. */
public record UsuarioDTO(String run, String nombre, String apellidos, String correo, String telefono,
                         String region, String comuna, String direccion, String tipoUsuario, boolean activo,
                         String fechaNacimiento) {

    public static UsuarioDTO de(Usuario u) {
        return new UsuarioDTO(u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(),
                u.getTelefono() == null ? "" : u.getTelefono(),
                u.getRegion(), u.getComuna(), u.getDireccion(), u.getRol().getNombre(), u.isActivo(),
                u.getFechaNacimiento() == null ? "" : u.getFechaNacimiento().toString());
    }
}
