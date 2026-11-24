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

    @Test
    void clienteNoPuedeVerPedidoAjeno() {
        Pedido p = new Pedido();
        p.setNumero(2L);
        p.setFecha(LocalDateTime.now());
        p.setEstado(EstadosPedido.PAGADA);
        p.setClienteCorreo("otra@gmail.com");
        p.setClienteNombre("Otra");
        p.setClienteApellidos("Persona");
        when(pedidos.findByNumero(2L)).thenReturn(Optional.of(p));
        assertThrows(Excepciones.Prohibido.class, () -> service.obtener(2L, cliente));
    }
}
