package cl.sonidovivo.productos.controller;

import cl.sonidovivo.productos.dto.ProductoDtos.ItemCotizado;
import cl.sonidovivo.productos.dto.ProductoDtos.ItemsRequest;
import cl.sonidovivo.productos.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Endpoints que solo usa ms-pedidos (protegidos con el header X-Internal-Key).
 * Son la "integración entre microservicios": el pedido no confía en precios ni stock enviados por el navegador.
 */
@RestController
@RequestMapping("/api/v1/internal/stock")
@Tag(name = "Interno (servicio a servicio)", description = "Requiere header X-Internal-Key")
public class StockInternoController {

    private final ProductoService service;

    public StockInternoController(ProductoService service) {
        this.service = service;
    }

    @PostMapping("/cotizar")
    @Operation(summary = "Calcula precios oficiales sin tocar el stock")
    public List<ItemCotizado> cotizar(@Valid @RequestBody ItemsRequest req) {
        return service.cotizar(req.items());
    }

    @PostMapping("/reservar")
    @Operation(summary = "Descuenta stock (todo o nada)", description = "409 si algún producto no tiene stock suficiente.")
    public List<ItemCotizado> reservar(@Valid @RequestBody ItemsRequest req) {
        return service.reservar(req.items());
    }

    @PostMapping("/reponer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Devuelve unidades al stock (pedido anulado)")
    public void reponer(@Valid @RequestBody ItemsRequest req) {
        service.reponer(req.items());
    }
}
