package cl.sonidovivo.pedidos;

import cl.sonidovivo.pedidos.dto.PedidoDtos.ClienteRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.CrearPedidoRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.DireccionRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemCotizado;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ItemRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.PedidoDTO;
import cl.sonidovivo.pedidos.exception.Excepciones;
import cl.sonidovivo.pedidos.model.EstadosPedido;
import cl.sonidovivo.pedidos.model.Pedido;
import cl.sonidovivo.pedidos.repository.PedidoRepository;
import cl.sonidovivo.pedidos.security.UsuarioAutenticado;
import cl.sonidovivo.pedidos.service.PedidoService;
import cl.sonidovivo.pedidos.service.ProductosClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PedidoServiceTest {

    private PedidoRepository pedidos;
    private ProductosClient productos;
    private PedidoService service;
    private final UsuarioAutenticado cliente = new UsuarioAutenticado("cliente@gmail.com", "187654327", "Cliente", "Cliente");
    private final List<ItemCotizado> cotizados = List.of(new ItemCotizado("GE001", "Guitarra", 160000, 2));

    @BeforeEach
    void preparar() {
        pedidos = mock(PedidoRepository.class);
        productos = mock(ProductosClient.class);
        service = new PedidoService(pedidos, productos);
        when(pedidos.save(any(Pedido.class))).thenAnswer(inv -> {
            Pedido p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 7L);
            return p;
        });
        when(productos.cotizar(anyList())).thenReturn(cotizados);
        when(productos.reservar(anyList())).thenReturn(cotizados);
    }

    private CrearPedidoRequest request(boolean simularRechazo) {
        return new CrearPedidoRequest(new ClienteRequest("Cliente", "Demo"),
                new DireccionRequest("Av. Siempre Viva 123", "", "Región de Valparaíso", "Viña del Mar", ""),
                EstadosPedido.DESPACHO, "Webpay", List.of(new ItemRequest("GE001", 2)), simularRechazo);
    }

    @Test
    void pedidoPagadoDescuentaStockYPartePreparandose() {
        PedidoDTO dto = service.crear(request(false), cliente);
        assertEquals(EstadosPedido.PAGADA, dto.estado());
        assertEquals(EstadosPedido.EN_PREPARACION, dto.estadoEnvio());
        assertEquals(320000, dto.total());
        assertEquals(100007L, dto.numero());
        verify(productos).reservar(anyList());
    }

    @Test
    void pagoRechazadoNoTocaElStock() {
        PedidoDTO dto = service.crear(request(true), cliente);
        assertEquals(EstadosPedido.RECHAZADA, dto.estado());
        verify(productos, never()).reservar(anyList());
    }

    @Test
    void sinStockQuedaRechazadoConMotivo() {
        when(productos.reservar(anyList())).thenThrow(new ProductosClient.StockInsuficiente("Stock insuficiente para Guitarra (disponible: 1)."));
        PedidoDTO dto = service.crear(request(false), cliente);
        assertEquals(EstadosPedido.RECHAZADA, dto.estado());
        assertEquals("Stock insuficiente para Guitarra (disponible: 1).", dto.motivo());
    }

    @Test
    void estadoDeEnvioNoRetrocede() {
        Pedido p = new Pedido();
        p.setNumero(1L);
        p.setFecha(LocalDateTime.now());
        p.setEstado(EstadosPedido.PAGADA);
        p.setEstadoEnvio("Despachado");
        when(pedidos.findByNumero(1L)).thenReturn(Optional.of(p));
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.cambiarEstadoEnvio(1L, "En preparación"));
        assertEquals("Entregado", service.cambiarEstadoEnvio(1L, "Entregado").estadoEnvio());
    }

    private Pedido pedidoDe(String run, String correo) {
        Pedido p = new Pedido();
        p.setNumero(2L);
        p.setFecha(LocalDateTime.now());
        p.setEstado(EstadosPedido.PAGADA);
        p.setClienteRun(run);
        p.setClienteCorreo(correo);
        p.setClienteNombre("Otra");
        p.setClienteApellidos("Persona");
        return p;
    }

    @Test
    void clienteNoPuedeVerPedidoAjeno() {
        when(pedidos.findByNumero(2L)).thenReturn(Optional.of(pedidoDe("203456786", "camila.rojas@gmail.com")));
        assertThrows(Excepciones.Prohibido.class, () -> service.obtener(2L, cliente));
    }

    @Test
    void clienteVeSuPedidoAunqueHayaCambiadoSuCorreo() {
        // El dueño se identifica por RUN: si el correo cambió, el pedido sigue siendo suyo
        when(pedidos.findByNumero(2L)).thenReturn(Optional.of(pedidoDe("187654327", "correo.antiguo@gmail.com")));
        assertEquals(2L, service.obtener(2L, cliente).numero());
    }

    @Test
    void misPedidosSeBuscanPorElRunDelToken() {
        when(pedidos.findByClienteRunOrderByFechaDesc("187654327")).thenReturn(List.of(pedidoDe("187654327", "cliente@gmail.com")));
        assertEquals(1, service.mios(cliente).size());
        verify(pedidos).findByClienteRunOrderByFechaDesc("187654327");
    }

    @Test
    void vendedorPuedeVerPedidosDeCualquierCliente() {
        UsuarioAutenticado vendedor = new UsuarioAutenticado("vendedor@duoc.cl", "172345670", "Vendedor", "Vendedor");
        when(pedidos.findByNumero(2L)).thenReturn(Optional.of(pedidoDe("203456786", "camila.rojas@gmail.com")));
        assertEquals(2L, service.obtener(2L, vendedor).numero());
    }

    @Test
    void noSeCreaPedidoSinClienteIdentificado() {
        UsuarioAutenticado sinRun = new UsuarioAutenticado("cliente@gmail.com", null, "Cliente", "Cliente");
        assertThrows(Excepciones.Prohibido.class, () -> service.crear(request(false), sinRun));
        verify(pedidos, never()).save(any(Pedido.class));
    }
}
