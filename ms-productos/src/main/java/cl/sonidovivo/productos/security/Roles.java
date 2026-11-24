package cl.sonidovivo.productos.security;

import java.util.List;
import java.util.Locale;

/** Roles del sistema (RBAC). El nombre visible es el mismo que usa el frontend. */
public final class Roles {

    public static final String ADMINISTRADOR = "Administrador";
    public static final String VENDEDOR = "Vendedor";
    public static final String CLIENTE = "Cliente";

    public static final List<String> TODOS = List.of(ADMINISTRADOR, VENDEDOR, CLIENTE);

    private Roles() {
    }

    /** "Administrador" -> "ROLE_ADMINISTRADOR" (formato que espera hasRole / hasAnyRole). */
    public static String authority(String rol) {
        return "ROLE_" + (rol == null ? "ANONIMO" : rol.toUpperCase(Locale.ROOT));
    }
}
