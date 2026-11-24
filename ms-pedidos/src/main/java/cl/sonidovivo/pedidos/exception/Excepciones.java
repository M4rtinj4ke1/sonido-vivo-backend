package cl.sonidovivo.pedidos.exception;

/** Excepciones de negocio. El GlobalExceptionHandler las transforma en respuestas JSON. */
public final class Excepciones {

    private Excepciones() {
    }

    /** 404: el recurso pedido no existe. */
    public static class RecursoNoEncontrado extends RuntimeException {
        public RecursoNoEncontrado(String mensaje) {
            super(mensaje);
        }
    }

    /** 409: la operación rompe una regla de negocio (duplicado, stock insuficiente, etc.). */
    public static class ReglaNegocio extends RuntimeException {
        public ReglaNegocio(String mensaje) {
            super(mensaje);
        }
    }

    /** 400: los datos enviados no son válidos. */
    public static class SolicitudInvalida extends RuntimeException {
        public SolicitudInvalida(String mensaje) {
            super(mensaje);
        }
    }

    /** 401: credenciales incorrectas o token de renovación no válido. */
    public static class NoAutorizado extends RuntimeException {
        public NoAutorizado(String mensaje) {
            super(mensaje);
        }
    }

    /** 403: el usuario está autenticado pero no puede hacer esta acción. */
    public static class Prohibido extends RuntimeException {
        public Prohibido(String mensaje) {
            super(mensaje);
        }
    }

    /** 503: otro microservicio no respondió. */
    public static class ServicioNoDisponible extends RuntimeException {
        public ServicioNoDisponible(String mensaje) {
            super(mensaje);
        }
    }
}
