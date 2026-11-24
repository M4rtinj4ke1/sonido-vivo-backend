package cl.sonidovivo.productos.controller;

import cl.sonidovivo.productos.dto.ProductoDTO;
import cl.sonidovivo.productos.dto.ProductoDtos.ProductoRequest;
import cl.sonidovivo.productos.dto.ProductoDtos.StockRequest;
import cl.sonidovivo.productos.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catálogo de productos.
 * GET público (la tienda muestra el catálogo sin iniciar sesión).
 * Crear / editar / eliminar / cambiar stock: Administrador. Ver críticos: Administrador y Vendedor (solo lectura).
 */
@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catálogo, ofertas y stock")
public class ProductoController {

    private final ProductoService service;

    public ProductoController(ProductoService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar productos (público)", description = "Filtros opcionales: categoria, q (texto), ofertas=true")
    public List<ProductoDTO> listar(
            @Parameter(description = "Nombre de la categoría") @RequestParam(required = false) String categoria,
            @Parameter(description = "Busca en nombre y marca") @RequestParam(required = false) String q,
            @Parameter(description = "Solo productos con descuento") @RequestParam(defaultValue = "false") boolean ofertas) {
        return service.listar(categoria, q, ofertas);
    }

    @GetMapping("/criticos")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Productos con stock crítico o agotados")
    public List<ProductoDTO> criticos() {
        return service.criticos();
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Detalle de un producto (público)")
    public ProductoDTO obtener(@PathVariable String codigo) {
        return service.obtener(codigo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear producto")
    public ProductoDTO crear(@Valid @RequestBody ProductoRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{codigo}")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Editar producto", description = "El código no se modifica.")
    public ProductoDTO actualizar(@PathVariable String codigo, @Valid @RequestBody ProductoRequest req) {
        return service.actualizar(codigo, req);
    }

    @PatchMapping("/{codigo}/stock")
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Actualizar solo el stock (Administrador)")
    public ProductoDTO actualizarStock(@PathVariable String codigo, @Valid @RequestBody StockRequest req) {
        return service.actualizarStock(codigo, req.stock());
    }

    @DeleteMapping("/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar producto")
    public void eliminar(@PathVariable String codigo) {
        service.eliminar(codigo);
    }
}
