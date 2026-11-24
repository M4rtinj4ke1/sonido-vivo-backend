package cl.sonidovivo.pedidos.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Convierte cualquier excepción en un JSON con el formato {@link ApiError}. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Excepciones.RecursoNoEncontrado.class)
    public ResponseEntity<ApiError> noEncontrado(RuntimeException e, HttpServletRequest req) {
        return responder(HttpStatus.NOT_FOUND, e.getMessage(), req);
    }

    @ExceptionHandler(Excepciones.ReglaNegocio.class)
    public ResponseEntity<ApiError> reglaNegocio(RuntimeException e, HttpServletRequest req) {
        return responder(HttpStatus.CONFLICT, e.getMessage(), req);
    }

    @ExceptionHandler({Excepciones.SolicitudInvalida.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> solicitudInvalida(RuntimeException e, HttpServletRequest req) {
        String mensaje = e instanceof MethodArgumentTypeMismatchException ? "Parámetro con formato incorrecto." : e.getMessage();
        return responder(HttpStatus.BAD_REQUEST, mensaje, req);
    }

    @ExceptionHandler(Excepciones.ServicioNoDisponible.class)
    public ResponseEntity<ApiError> servicioNoDisponible(RuntimeException e, HttpServletRequest req) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> jsonInvalido(HttpMessageNotReadableException e, HttpServletRequest req) {
        return responder(HttpStatus.BAD_REQUEST, "El cuerpo de la petición no es un JSON válido.", req);
    }

    @ExceptionHandler(Excepciones.NoAutorizado.class)
    public ResponseEntity<ApiError> noAutorizado(RuntimeException e, HttpServletRequest req) {
        return responder(HttpStatus.UNAUTHORIZED, e.getMessage(), req);
    }

    @ExceptionHandler({Excepciones.Prohibido.class, AccessDeniedException.class})
    public ResponseEntity<ApiError> prohibido(RuntimeException e, HttpServletRequest req) {
        String mensaje = e instanceof Excepciones.Prohibido ? e.getMessage() : "No tienes permisos para realizar esta acción.";
        return responder(HttpStatus.FORBIDDEN, mensaje, req);
    }

    /** Errores de @Valid: devuelve un mapa campo -> mensaje para mostrarlo en el formulario. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacion(MethodArgumentNotValidException e, HttpServletRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> errores.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ApiError cuerpo = new ApiError(OffsetDateTime.now().toString(), 400, "Bad Request",
                "Hay datos inválidos en la solicitud.", req.getRequestURI(), errores);
        return ResponseEntity.badRequest().body(cuerpo);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> rutaInexistente(NoResourceFoundException e, HttpServletRequest req) {
        return responder(HttpStatus.NOT_FOUND, "La ruta solicitada no existe.", req);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> inesperado(Exception e, HttpServletRequest req) {
        // Errores propios de Spring MVC (método no permitido, media type, etc.) traen su código HTTP
        if (e instanceof ErrorResponse respuesta) {
            HttpStatus estado = HttpStatus.valueOf(respuesta.getStatusCode().value());
            return responder(estado, e.getMessage(), req);
        }
        log.error("Error no controlado en {}", req.getRequestURI(), e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrió un error inesperado en el servidor.", req);
    }

    private ResponseEntity<ApiError> responder(HttpStatus estado, String mensaje, HttpServletRequest req) {
        return ResponseEntity.status(estado)
                .body(ApiError.de(estado.value(), estado.getReasonPhrase(), mensaje, req.getRequestURI()));
    }
}
