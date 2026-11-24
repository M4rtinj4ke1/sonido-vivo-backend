package cl.sonidovivo.pedidos.model;

import java.util.List;

/** Valores permitidos para los estados del pedido (los mismos textos que muestra el frontend). */
public final class EstadosPedido {

    public static final String PAGADA = "Pagada";
    public static final String RECHAZADA = "Rechazada";

    /** Estados de envío en el orden en que avanzan. No se puede retroceder. */
    public static final List<String> ENVIO = List.of("En preparación", "Despachado", "Entregado");
    public static final String EN_PREPARACION = ENVIO.get(0);
    public static final String ENTREGADO = ENVIO.get(2);

    public static final String DESPACHO = "Despacho a domicilio";
    public static final String RETIRO = "Retiro en tienda";
    public static final List<String> TIPOS_ENTREGA = List.of(DESPACHO, RETIRO);

    public static final List<String> MEDIOS_PAGO = List.of("Webpay", "Transferencia");

    /** Dirección de la tienda física (para pedidos con retiro). */
    public static final String TIENDA_CALLE = "Av. Libertad 123";
    public static final String TIENDA_COMUNA = "Viña del Mar";
    public static final String TIENDA_REGION = "Región de Valparaíso";

    private EstadosPedido() {
    }
}
