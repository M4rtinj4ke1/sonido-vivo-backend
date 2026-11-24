package cl.sonidovivo.productos.service;

import cl.sonidovivo.productos.dto.ProductoDTO;
import cl.sonidovivo.productos.dto.ProductoDtos.ItemCantidad;
import cl.sonidovivo.productos.dto.ProductoDtos.ItemCotizado;
import cl.sonidovivo.productos.dto.ProductoDtos.ProductoRequest;
import cl.sonidovivo.productos.exception.Excepciones;
import cl.sonidovivo.productos.model.Categoria;
import cl.sonidovivo.productos.model.Producto;
import cl.sonidovivo.productos.repository.CategoriaRepository;
import cl.sonidovivo.productos.repository.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Reglas de negocio del catálogo:
 * - Código de producto único; la categoría debe existir.
 * - Precio, stock y stock crítico no negativos; descuento entre 0 y 90%.
 * - El stock se descuenta automáticamente al confirmar un pedido, con bloqueo para evitar sobreventa.
 */
@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;

    public ProductoService(ProductoRepository productos, CategoriaRepository categorias) {
        this.productos = productos;
        this.categorias = categorias;
    }

    /** Lista con filtros opcionales: categoría (nombre), texto (nombre o marca, sin tildes) y solo ofertas. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> listar(String categoria, String texto, boolean soloOfertas) {
        String termino = normalizar(texto);
        return productos.listarTodos().stream()
                .filter(p -> categoria == null || categoria.isBlank() || p.getCategoria().getNombre().equalsIgnoreCase(categoria))
                .filter(p -> termino.isEmpty() || normalizar(p.getNombre()).contains(termino)
                        || normalizar(p.getMarca()).contains(termino))
                .filter(p -> !soloOfertas || p.getDescuento() > 0)
                .map(ProductoDTO::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(String codigo) {
        return ProductoDTO.de(buscar(codigo));
    }

    /** Productos agotados o bajo su stock crítico, del más urgente al menos urgente. */
    @Transactional(readOnly = true)
    public List<ProductoDTO> criticos() {
        return productos.listarTodos().stream()
                .filter(Producto::esCritico)
                .sorted(Comparator.comparingInt((Producto p) -> p.getStock() == 0 ? 0 : 1)
                        .thenComparingInt(p -> p.getStock() - p.getStockCritico())
                        .thenComparing(Producto::getNombre))
                .map(ProductoDTO::de)
                .toList();
    }

    @Transactional
    public ProductoDTO crear(ProductoRequest req) {
        if (req.codigo() == null || req.codigo().isBlank()) {
            throw new Excepciones.SolicitudInvalida("El código es requerido.");
        }
        String codigo = req.codigo().trim().toUpperCase(Locale.ROOT);
        if (productos.existsByCodigoIgnoreCase(codigo)) {
            throw new Excepciones.ReglaNegocio("Ya existe un producto con ese código.");
        }
        Producto p = new Producto();
        p.setCodigo(codigo);
        copiar(p, req);
        return ProductoDTO.de(productos.save(p));
    }

    @Transactional
    public ProductoDTO actualizar(String codigo, ProductoRequest req) {
        Producto p = buscar(codigo);
        copiar(p, req);
        return ProductoDTO.de(p);
    }

    /** Cambia solo el stock (Administrador). */
    @Transactional
    public ProductoDTO actualizarStock(String codigo, int stock) {
        if (stock < 0) throw new Excepciones.SolicitudInvalida("El stock debe ser un número entero mayor o igual a 0.");
        Producto p = buscar(codigo);
        p.setStock(stock);
        return ProductoDTO.de(p);
    }

    @Transactional
    public void eliminar(String codigo) {
        productos.delete(buscar(codigo));
    }

    // ------------------------------------------------------------ operaciones internas de stock

    /** Devuelve nombre y precio oficial (con descuento) de cada ítem, sin tocar el stock. */
    @Transactional(readOnly = true)
    public List<ItemCotizado> cotizar(List<ItemCantidad> items) {
        Map<String, Integer> cantidades = agrupar(items);
        return cantidades.entrySet().stream()
                .map(e -> {
                    Producto p = buscar(e.getKey());
                    return new ItemCotizado(p.getCodigo(), p.getNombre(), p.precioFinal(), e.getValue());
                })
                .toList();
    }

    /**
     * Descuenta el stock de todos los ítems en UNA transacción:
     * si algún producto no alcanza, no se descuenta ninguno (todo o nada) y se responde 409.
     */
    @Transactional
    public List<ItemCotizado> reservar(List<ItemCantidad> items) {
        Map<String, Integer> cantidades = agrupar(items);
        Map<String, Producto> bloqueados = productos.bloquearPorCodigos(cantidades.keySet()).stream()
                .collect(Collectors.toMap(p -> p.getCodigo().toUpperCase(Locale.ROOT), Function.identity()));

        for (Map.Entry<String, Integer> e : cantidades.entrySet()) {
            Producto p = bloqueados.get(e.getKey());
            if (p == null) throw new Excepciones.RecursoNoEncontrado("El producto " + e.getKey() + " no existe.");
            if (p.getStock() < e.getValue()) {
                throw new Excepciones.ReglaNegocio("Stock insuficiente para " + p.getNombre()
                        + " (disponible: " + p.getStock() + ").");
            }
        }
        return cantidades.entrySet().stream()
                .map(e -> {
                    Producto p = bloqueados.get(e.getKey());
                    p.setStock(p.getStock() - e.getValue());
                    return new ItemCotizado(p.getCodigo(), p.getNombre(), p.precioFinal(), e.getValue());
                })
                .toList();
    }

    /** Devuelve unidades al stock (cuando se anula un pedido que no fue entregado). */
    @Transactional
    public void reponer(List<ItemCantidad> items) {
        Map<String, Integer> cantidades = agrupar(items);
        productos.bloquearPorCodigos(cantidades.keySet())
                .forEach(p -> p.setStock(p.getStock() + cantidades.getOrDefault(p.getCodigo().toUpperCase(Locale.ROOT), 0)));
    }

    // ------------------------------------------------------------ auxiliares

    private Producto buscar(String codigo) {
        return productos.findByCodigoIgnoreCase(codigo)
                .orElseThrow(() -> new Excepciones.RecursoNoEncontrado("Producto no encontrado: " + codigo));
    }

    private void copiar(Producto p, ProductoRequest req) {
        Categoria categoria = categorias.findByNombreIgnoreCase(req.categoria().trim())
                .orElseThrow(() -> new Excepciones.SolicitudInvalida("La categoría " + req.categoria() + " no existe."));
        p.setNombre(req.nombre().trim());
        p.setMarca(req.marca() == null ? "" : req.marca().trim());
        p.setCategoria(categoria);
        p.setPrecio(req.precio());
        p.setStock(req.stock());
        p.setStockCritico(req.stockCritico() == null ? 0 : req.stockCritico());
        p.setDescuento(req.descuento() == null ? 0 : req.descuento());
        p.setDescripcion(req.descripcion() == null ? "" : req.descripcion().trim());
        p.setImagen(req.imagen() == null ? "" : req.imagen().trim());
    }

    /** Suma cantidades si el mismo código viene repetido. Mantiene el orden original. */
    static Map<String, Integer> agrupar(List<ItemCantidad> items) {
        if (items == null || items.isEmpty()) throw new Excepciones.SolicitudInvalida("El pedido no tiene productos.");
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (ItemCantidad item : items) {
            if (item.cantidad() == null || item.cantidad() < 1) {
                throw new Excepciones.SolicitudInvalida("La cantidad mínima por producto es 1.");
            }
            cantidades.merge(item.codigo().trim().toUpperCase(Locale.ROOT), item.cantidad(), Integer::sum);
        }
        return cantidades;
    }

    static String normalizar(String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
}
