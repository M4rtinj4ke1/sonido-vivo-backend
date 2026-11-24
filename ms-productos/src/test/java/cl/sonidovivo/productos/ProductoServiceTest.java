package cl.sonidovivo.productos;

import cl.sonidovivo.productos.dto.ProductoDtos.ItemCantidad;
import cl.sonidovivo.productos.dto.ProductoDtos.ItemCotizado;
import cl.sonidovivo.productos.exception.Excepciones;
import cl.sonidovivo.productos.model.Categoria;
import cl.sonidovivo.productos.model.Producto;
import cl.sonidovivo.productos.repository.CategoriaRepository;
import cl.sonidovivo.productos.repository.ProductoRepository;
import cl.sonidovivo.productos.service.ProductoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductoServiceTest {

    private ProductoRepository productos;
    private ProductoService service;
    private Producto guitarra;

    @BeforeEach
    void preparar() {
        productos = mock(ProductoRepository.class);
        service = new ProductoService(productos, mock(CategoriaRepository.class));
        guitarra = producto("GE001", 200000, 20, 3);
        when(productos.bloquearPorCodigos(any())).thenReturn(List.of(guitarra));
    }

    private Producto producto(String codigo, int precio, int descuento, int stock) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre("Guitarra");
        p.setPrecio(precio);
        p.setDescuento(descuento);
        p.setStock(stock);
        p.setStockCritico(1);
        p.setCategoria(new Categoria("Guitarras"));
        return p;
    }

    @Test
    void precioFinalAplicaDescuento() {
        assertEquals(160000, guitarra.precioFinal());
    }

    @Test
    void reservarDescuentaStockYUsaPrecioOficial() {
        List<ItemCotizado> items = service.reservar(List.of(new ItemCantidad("ge001", 2)));
        assertEquals(1, guitarra.getStock());
        assertEquals(160000, items.get(0).precioUnitario());
    }

    @Test
    void reservarSumaCodigosRepetidos() {
        service.reservar(List.of(new ItemCantidad("GE001", 1), new ItemCantidad("GE001", 2)));
        assertEquals(0, guitarra.getStock());
    }

    @Test
    void reservarSinStockSuficienteNoDescuentaNada() {
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.reservar(List.of(new ItemCantidad("GE001", 4))));
        assertEquals(3, guitarra.getStock());
    }

    @Test
    void productoCriticoCuandoStockBajaDelMinimo() {
        assertFalse(guitarra.esCritico());
        guitarra.setStock(1);
        assertTrue(guitarra.esCritico());
    }
}
