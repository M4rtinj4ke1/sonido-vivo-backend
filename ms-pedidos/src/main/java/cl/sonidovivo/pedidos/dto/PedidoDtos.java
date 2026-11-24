package cl.sonidovivo.pedidos.dto;

import cl.sonidovivo.pedidos.model.Pedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

/** DTOs de pedidos. Los nombres de campos coinciden con los que usa el frontend React. */
public final class PedidoDtos {

    private PedidoDtos() {
    }

    // ------------------------------------------------------------ entrada

    public record ItemRequest(
            @NotBlank(message = "El código es requerido.") String codigo,
            @NotNull @Min(value = 1, message = "La cantidad mínima es 1.") Integer cantidad) {
    }

    public record ClienteRequest(
            @NotBlank(message = "El nombre es requerido.") @Size(max = 50) String nombre,
            @NotBlank(message = "Los apellidos son requeridos.") @Size(max = 100) String apellidos) {
    }

    public record DireccionRequest(
            @Size(max = 150) String calle,
            @Size(max = 50) String departamento,
            @Size(max = 80) String region,
            @Size(max = 80) String comuna,
            @Size(max = 300) String indicaciones) {
    }

    /**
     * El navegador solo envía QUÉ productos y CUÁNTOS. Precios y stock los define ms-productos.
     * simularRechazo: permite demostrar el flujo de pago rechazado (no hay pasarela real).
     */
    public record CrearPedidoRequest(
            @NotNull @Valid ClienteRequest cliente,
            @Valid DireccionRequest direccion,
            @NotBlank(message = "Selecciona despacho o retiro en tienda.") String tipoEntrega,
            @NotBlank(message = "Selecciona un medio de pago.") String medioPago,
            @NotEmpty(message = "El carrito está vacío.") List<@Valid ItemRequest> items,
            boolean simularRechazo) {
    }

    public record EstadoEnvioRequest(@NotBlank(message = "El estado de envío es requerido.") String estadoEnvio) {
    }

    // ------------------------------------------------------------ salida

    public record ClienteDTO(String run, String nombre, String apellidos, String correo) {
    }

    public record DireccionDTO(String calle, String departamento, String region, String comuna, String indicaciones) {
    }

    public record ItemDTO(String codigo, String nombre, int precio, int cantidad, int subtotal) {
    }

    public record PedidoDTO(Long numero, String codigo, String fecha, String estado, String estadoEnvio,
                            String medioPago, String motivo, String tipoEntrega, ClienteDTO cliente,
                            DireccionDTO direccion, List<ItemDTO> items, int total, int unidades) {

        public static PedidoDTO de(Pedido p) {
            return new PedidoDTO(p.getNumero(), "ORDER" + p.getNumero(), p.getFecha().toString(), p.getEstado(),
                    p.getEstadoEnvio(), p.getMedioPago(), p.getMotivo() == null ? "" : p.getMotivo(), p.getTipoEntrega(),
                    new ClienteDTO(p.getClienteRun(), p.getClienteNombre(), p.getClienteApellidos(), p.getClienteCorreo()),
                    new DireccionDTO(nz(p.getCalle()), nz(p.getDepartamento()), nz(p.getRegion()), nz(p.getComuna()),
                            nz(p.getIndicaciones())),
                    p.getDetalles().stream().map(d -> new ItemDTO(d.getProductoCodigo(), d.getProductoNombre(),
                            d.getPrecioUnitario(), d.getCantidad(), d.subtotal())).toList(),
                    p.getTotal(), p.unidades());
        }

        private static String nz(String s) {
            return s == null ? "" : s;
        }
    }

    public record ProductoVendidoDTO(String codigo, String nombre, int unidades, long total) {
    }

    /** Resumen de ventas por período (lo pide el dueño en el caso). */
    public record ResumenVentasDTO(String desde, String hasta, long pedidosPagados, long pedidosRechazados,
                                   long totalVendido, long unidadesVendidas, long ticketPromedio,
                                   Map<String, Long> pedidosPorEstadoEnvio, List<ProductoVendidoDTO> masVendidos) {
    }

    // ------------------------------------------------------------ comunicación con ms-productos

    public record ItemCantidad(String codigo, Integer cantidad) {
    }

    public record ItemsRequest(List<ItemCantidad> items) {
    }

    public record ItemCotizado(String codigo, String nombre, int precioUnitario, int cantidad) {
    }
}
