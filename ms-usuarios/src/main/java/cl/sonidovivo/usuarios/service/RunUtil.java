package cl.sonidovivo.usuarios.service;

import java.util.List;
import java.util.Locale;

/** Validaciones de RUN chileno y dominio de correo (mismas reglas que el frontend). */
public final class RunUtil {

    public static final List<String> DOMINIOS_PERMITIDOS = List.of("duoc.cl", "profesor.duoc.cl", "gmail.com");

    private RunUtil() {
    }

    /** "19.011.029-k" -> "19011029K" */
    public static String limpiar(String run) {
        return run == null ? "" : run.replaceAll("[.\\-\\s]", "").toUpperCase(Locale.ROOT);
    }

    /** Valida formato y dígito verificador (módulo 11). */
    public static boolean esValido(String run) {
        String valor = limpiar(run);
        if (!valor.matches("^[1-9]\\d{0,7}[0-9K]$")) return false;
        String cuerpo = valor.substring(0, valor.length() - 1);
        return valor.substring(valor.length() - 1).equals(calcularDv(cuerpo));
    }

    public static String calcularDv(String cuerpo) {
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplo;
            multiplo = multiplo == 7 ? 2 : multiplo + 1;
        }
        int resto = 11 - (suma % 11);
        return resto == 11 ? "0" : resto == 10 ? "K" : String.valueOf(resto);
    }

    public static boolean dominioPermitido(String correo) {
        if (correo == null || !correo.contains("@")) return false;
        return DOMINIOS_PERMITIDOS.contains(correo.substring(correo.indexOf('@') + 1).toLowerCase(Locale.ROOT));
    }
}
