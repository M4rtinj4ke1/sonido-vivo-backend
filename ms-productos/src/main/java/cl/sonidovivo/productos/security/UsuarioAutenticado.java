package cl.sonidovivo.productos.security;

/** Datos del usuario que vienen dentro del token (se obtiene con @AuthenticationPrincipal). */
public record UsuarioAutenticado(String correo, String run, String nombre, String rol) {

    public boolean esPersonal() {
        return Roles.ADMINISTRADOR.equals(rol) || Roles.VENDEDOR.equals(rol);
    }
}
