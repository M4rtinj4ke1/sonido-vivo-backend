package cl.sonidovivo.pedidos.service;

import cl.sonidovivo.pedidos.dto.PedidoDtos.CrearPedidoRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.DireccionRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemCantidad;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemCotizado;
import cl.sonidovivo.pedidos.dto.PedidoDtos.PedidoDTO;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ProductoVendidoDTO;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ResumenVentasDTO;
import cl.sonidovivo.pedidos.exception.Excepciones;
import cl.sonidovivo.pedidos.model.DetallePedido;
import cl.sonidovivo.pedidos.model.EstadosPedido;
import cl.sonidovivo.pedidos.model.Pedido;
import cl.sonidovivo.pedidos.repository.PedidoRepository;
import cl.sonidovivo.pedidos.security.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Flujo de compra y reglas de negocio de los pedidos:
 * 1. El cliente envía productos y cantidades (nunca precios).
 * 2. ms-productos cotiza los precios oficiales y descuenta el stock en una sola transacción.
 * 3. Si el stock no alcanza o el pago es rechazado, el pedido queda "Rechazada" y el stock no cambia.
 * 4. Un pedido pagado parte "En preparación" y solo avanza: Despachado -> Entregado.
 * 5. Un cliente solo ve sus pedidos; Administrador y Vendedor ven todos.
 */
@Service
public class PedidoService {

    static final String MOTIVO_PAGO_RECHAZADO = "El medio de pago fue rechazado por el banco emisor.";
    static final long BASE_NUMERO = 100000L;

    private final PedidoRepository pedidos;
    private final ProductosClient productos;

    public PedidoService(PedidoRepository pedidos, ProductosClient productos) {
        this.pedidos = pedidos;
        this.productos = productos;
    }

    @Transactional
    public PedidoDTO crear(CrearPedidoRequest req, UsuarioAutenticado cliente) {
        // El dueño del pedido es siempre el cliente del token (no se acepta un RUN enviado en el cuerpo)
        if (cliente.run() == null || cliente.run().isBlank()) {
            throw new Excepciones.Prohibido("Tu sesión no identifica a un cliente. Vuelve a iniciar sesión.");
        }
        validarEntrega(req);
        List<ItemCantidad> items = req.items().stream().map(i -> new ItemCantidad(i.codigo(), i.cantidad())).toList();

        // Precios oficiales (también se usan si el pedido termina rechazado)
        List<ItemCotizado> detalle = productos.cotizar(items);
        String estado = EstadosPedido.PAGADA;
        String motivo = null;

        if (req.simularRechazo()) {
            estado = EstadosPedido.RECHAZADA;
            motivo = MOTIVO_PAGO_RECHAZADO;
        } else {
            try {
                detalle = productos.reservar(items); // descuenta el stock (todo o nada)
            } catch (ProductosClient.StockInsuficiente e) {
                estado = EstadosPedido.RECHAZADA;
                motivo = e.getMessage();
            }
        }

        Pedido p = new Pedido();
        p.setFecha(LocalDateTime.now());
        p.setEstado(estado);
        p.setEstadoEnvio(EstadosPedido.PAGADA.equals(estado) ? EstadosPedido.EN_PREPARACION : null);
        p.setMotivo(motivo);
        p.setMedioPago(req.medioPago());
        p.setTipoEntrega(req.tipoEntrega());
        p.setClienteRun(cliente.run());
        p.setClienteCorreo(cliente.correo());
        p.setClienteNombre(req.cliente().nombre().trim());
        p.setClienteApellidos(req.cliente().apellidos().trim());
        copiarDireccion(p, req);
        detalle.forEach(i -> p.agregarDetalle(new DetallePedido(i.codigo(), i.nombre(), i.precioUnitario(), i.cantidad())));

        Pedido guardado = pedidos.save(p);
        guardado.setNumero(BASE_NUMERO + guardado.getId()); // número correlativo visible para el cliente
        return PedidoDTO.de(guardado);
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> listar(String run) {
        List<Pedido> lista = (run == null || run.isBlank())
                ? pedidos.findAllByOrderByFechaDesc()
                : pedidos.findByClienteRunOrderByFechaDesc(run.trim().toUpperCase());
        return lista.stream().map(PedidoDTO::de).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoDTO> mios(UsuarioAutenticado actual) {
        // El RUN viene del token firmado: el cliente no puede pedir los pedidos de otro
        return pedidos.findByClienteRunOrderByFechaDesc(actual.run()).stream().map(PedidoDTO::de).toList();
    }

    /** Un cliente solo puede ver sus propios pedidos (Administrador y Vendedor ven todos). */
    @Transactional(readOnly = true)
    public PedidoDTO obtener(Long numero, UsuarioAutenticado actual) {
        Pedido p = buscar(numero);
        if (!actual.esPersonal() && !esDueno(p, actual)) {
            throw new Excepciones.Prohibido("No puedes ver pedidos de otros clientes.");
        }
        return PedidoDTO.de(p);
    }

    private static boolean esDueno(Pedido p, UsuarioAutenticado actual) {
        return p.getClienteRun() != null && p.getClienteRun().equalsIgnoreCase(actual.run());
    }

    @Transactional
    public PedidoDTO cambiarEstadoEnvio(Long numero, String nuevoEstado) {
        Pedido p = buscar(numero);
        if (!EstadosPedido.ENVIO.contains(nuevoEstado)) {
            throw new Excepciones.SolicitudInvalida("Estado de envío no válido. Usa: " + String.join(", ", EstadosPedido.ENVIO) + ".");
        }
        if (!p.esPagado()) throw new Excepciones.ReglaNegocio("Solo se pueden despachar órdenes pagadas.");
        int actual = EstadosPedido.ENVIO.indexOf(p.getEstadoEnvio());
        if (EstadosPedido.ENVIO.indexOf(nuevoEstado) < actual) {
            throw new Excepciones.ReglaNegocio("No se puede volver a un estado anterior.");
        }
        p.setEstadoEnvio(nuevoEstado);
        return PedidoDTO.de(p);
    }

    /** Anular: si estaba pagado y no entregado, las unidades vuelven al stock. */
    @Transactional
    public void eliminar(Long numero) {
        Pedido p = buscar(numero);
        if (EstadosPedido.ENTREGADO.equals(p.getEstadoEnvio())) {
            throw new Excepciones.ReglaNegocio("No se puede eliminar un pedido que ya fue entregado.");
        }
        if (p.esPagado()) {
            productos.reponer(p.getDetalles().stream()
                    .map(d -> new ItemCantidad(d.getProductoCodigo(), d.getCantidad())).toList());
        }
        pedidos.delete(p);
    }

    /** Resumen de ventas entre dos fechas (incluidas). Sin fechas: últimos 30 días. */
    @Transactional(readOnly = true)
    public ResumenVentasDTO resumen(LocalDate desde, LocalDate hasta) {
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.minusDays(30) : desde;
        if (inicio.isAfter(fin)) throw new Excepciones.SolicitudInvalida("La fecha 'desde' no puede ser mayor que 'hasta'.");

        List<Pedido> periodo = pedidos.findByFechaBetweenOrderByFechaDesc(inicio.atStartOfDay(), fin.atTime(LocalTime.MAX));
        List<Pedido> pagados = periodo.stream().filter(Pedido::esPagado).toList();
        long total = pagados.stream().mapToLong(Pedido::getTotal).sum();
        long unidades = pagados.stream().mapToLong(Pedido::unidades).sum();

        Map<String, Long> porEstado = new LinkedHashMap<>();
        EstadosPedido.ENVIO.forEach(e -> porEstado.put(e, pagados.stream().filter(p -> e.equals(p.getEstadoEnvio())).count()));

        Map<String, ProductoVendidoDTO> vendidos = new LinkedHashMap<>();
        pagados.forEach(p -> p.getDetalles().forEach(d -> vendidos.merge(d.getProductoCodigo(),
                new ProductoVendidoDTO(d.getProductoCodigo(), d.getProductoNombre(), d.getCantidad(), d.subtotal()),
                (a, b) -> new ProductoVendidoDTO(a.codigo(), a.nombre(), a.unidades() + b.unidades(), a.total() + b.total()))));

        return new ResumenVentasDTO(inicio.toString(), fin.toString(), pagados.size(), periodo.size() - pagados.size(),
                total, unidades, pagados.isEmpty() ? 0 : total / pagados.size(), porEstado,
                vendidos.values().stream().sorted(Comparator.comparingInt(ProductoVendidoDTO::unidades).reversed()).limit(5).toList());
    }

    // ------------------------------------------------------------ auxiliares

    private Pedido buscar(Long numero) {
        return pedidos.findByNumero(numero)
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("Pedido no encontrado."));
    }

    private void validarEntrega(CrearPedidoRequest req) {
        if (!EstadosPedido.TIPOS_ENTREGA.contains(req.tipoEntrega())) {
            throw new Excepciones.SolicitudInvalida("Tipo de entrega no válido. Usa: " + String.join(", ", EstadosPedido.TIPOS_ENTREGA) + ".");
        }
        if (!EstadosPedido.MEDIOS_PAGO.contains(req.medioPago())) {
            throw new Excepciones.SolicitudInvalida("Medio de pago no válido. Usa: " + String.join(", ", EstadosPedido.MEDIOS_PAGO) + ".");
        }
        if (EstadosPedido.DESPACHO.equals(req.tipoEntrega())) {
            DireccionRequest d = req.direccion();
            if (d == null || vacio(d.calle()) || vacio(d.region()) || vacio(d.comuna())) {
                throw new Excepciones.SolicitudInvalida("Para despacho a domicilio indica calle, región y comuna.");
            }
        }
    }

    private void copiarDireccion(Pedido p, CrearPedidoRequest req) {
        if (EstadosPedido.RETIRO.equals(req.tipoEntrega())) {
            p.setCalle(EstadosPedido.TIENDA_CALLE);
            p.setComuna(EstadosPedido.TIENDA_COMUNA);
            p.setRegion(EstadosPedido.TIENDA_REGION);
            p.setDepartamento("");
            p.setIndicaciones("Retiro en tienda Sonido Vivo");
            return;
        }
        DireccionRequest d = req.direccion();
        p.setCalle(d.calle().trim());
        p.setDepartamento(d.departamento() == null ? "" : d.departamento().trim());
        p.setRegion(d.region());
        p.setComuna(d.comuna());
        p.setIndicaciones(d.indicaciones() == null ? "" : d.indicaciones().trim());
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
