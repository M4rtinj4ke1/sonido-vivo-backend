package cl.sonidovivo.productos.exception;

import java.time.OffsetDateTime;
import java.util.Map;

/** Formato único de error que devuelven todos los microservicios. */
public record ApiError(String timestamp, int status, String error, String mensaje, String ruta,
                       Map<String, String> errores) {

    public static ApiError de(int status, String error, String mensaje, String ruta) {
        return new ApiError(OffsetDateTime.now().toString(), status, error, mensaje, ruta, null);
    }
}
