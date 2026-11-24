package cl.sonidovivo.pedidos.service;

import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemCantidad;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemCotizado;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemsRequest;
import cl.sonidovivo.pedidos.exception.Excepciones;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cliente REST hacia ms-productos (comunicación entre microservicios).
 * Usa el header X-Internal-Key para las rutas /api/v1/internal/**.
 */
@Component
public class ProductosClient {

    private static final ParameterizedTypeReference<List<ItemCotizado>> LISTA_ITEMS = new ParameterizedTypeReference<>() {
    };
    private static final Pattern MENSAJE = Pattern.compile("\"mensaje\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final RestClient rest;

    public ProductosClient(@Value("${app.productos.url}") String urlProductos,
                           @Value("${app.internal-key}") String claveInterna) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(10));
        this.rest = RestClient.builder()
                .baseUrl(urlProductos)
                .requestFactory(fabrica)
                .defaultHeader("X-Internal-Key", claveInterna)
                .build();
    }

    /** Precios oficiales sin descontar stock. Lanza SolicitudInvalida si un producto no existe. */
    public List<ItemCotizado> cotizar(List<ItemCantidad> items) {
        try {
            return llamar("/api/v1/internal/stock/cotizar", items);
        } catch (HttpClientErrorException e) {
            throw new Excepciones.SolicitudInvalida(mensaje(e));
        }
    }

    /** Descuenta stock. Lanza StockInsuficiente (con el motivo) si ms-productos responde 409/404. */
    public List<ItemCotizado> reservar(List<ItemCantidad> items) {
        try {
            return llamar("/api/v1/internal/stock/reservar", items);
        } catch (HttpClientErrorException e) {
            throw new StockInsuficiente(mensaje(e));
        }
    }

    public void reponer(List<ItemCantidad> items) {
        try {
            rest.post().uri("/api/v1/internal/stock/reponer")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ItemsRequest(items))
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw noDisponible();
        }
    }

    private List<ItemCotizado> llamar(String ruta, List<ItemCantidad> items) {
        try {
            return rest.post().uri(ruta)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ItemsRequest(items))
                    .retrieve()
                    .body(LISTA_ITEMS);
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw noDisponible();
        }
    }

    private static Excepciones.ServicioNoDisponible noDisponible() {
        return new Excepciones.ServicioNoDisponible("El servicio de productos no está disponible. Intenta nuevamente.");
    }

    /** Extrae el campo "mensaje" del JSON de error de ms-productos. */
    static String mensaje(HttpClientErrorException e) {
        Matcher m = MENSAJE.matcher(e.getResponseBodyAsString());
        return m.find() ? m.group(1).replace("\\\"", "\"") : "No fue posible validar los productos del pedido.";
    }

    /** El stock no alcanzó: el pedido se registra como Rechazado con este motivo. */
    public static class StockInsuficiente extends RuntimeException {
        public StockInsuficiente(String mensaje) {
            super(mensaje);
        }
    }
}
