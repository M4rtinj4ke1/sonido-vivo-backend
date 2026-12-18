package cl.sonidovivo.pedidos.controller;

import cl.sonidovivo.pedidos.dto.PedidoDtos.CrearPedidoRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.EstadoEnvioRequest;
import cl.sonidovivo.pedidos.dto.PedidoDtos.PedidoDTO;
import cl.sonidovivo.pedidos.dto.PedidoDtos.ResumenVentasDTO;
import cl.sonidovivo.pedidos.security.UsuarioAutenticado;
import cl.sonidovivo.pedidos.service.PedidoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Pedidos. Todas las rutas requieren token.
 * Cliente: crear pedido y ver los suyos. Vendedor: ver todos (solo lectura).
 * Administrador: además cambia el estado de envío, anula pedidos y ve el resumen de ventas.
 */
@RestController
@RequestMapping("/api/v1/pedidos")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Pedidos", description = "Compra, seguimiento y administración de pedidos")
public class PedidoController {

    private final PedidoService service;

    public PedidoController(PedidoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENTE')")
    @Operation(summary = "Crear pedido (Cliente)",
            description = "Descuenta stock en ms-productos. Si no hay stock o el pago se rechaza, el pedido queda 'Rechazada'.")
    public PedidoDTO crear(@Valid @RequestBody CrearPedidoRequest req, @AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.crear(req, actual);
    }

    @GetMapping("/mios")
    @Operation(summary = "Mis pedidos (historial del usuario con sesión)")
    public List<PedidoDTO> mios(@AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.mios(actual);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','VENDEDOR')")
    @Operation(summary = "Listar todos los pedidos", description = "Filtro opcional por RUN del cliente (historial de un usuario).")
    public List<PedidoDTO> listar(@RequestParam(required = false) String run) {
        return service.listar(run);
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Resumen de ventas por período", description = "Fechas en formato yyyy-MM-dd. Por defecto: últimos 30 días.")
    public ResumenVentasDTO resumen(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return service.resumen(desde, hasta);
    }

    @GetMapping("/{numero}")
    @Operation(summary = "Detalle de un pedido", description = "El cliente solo puede ver los suyos.")
    public PedidoDTO obtener(@PathVariable Long numero, @AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.obtener(numero, actual);
    }

    @PatchMapping("/{numero}/estado-envio")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Cambiar estado de envío", description = "En preparación -> Despachado -> Entregado (no se retrocede).")
    public PedidoDTO cambiarEstado(@PathVariable Long numero, @Valid @RequestBody EstadoEnvioRequest req) {
        return service.cambiarEstadoEnvio(numero, req.estadoEnvio());
    }

    @DeleteMapping("/{numero}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Anular pedido", description = "Repone el stock si el pedido estaba pagado y no entregado.")
    public void eliminar(@PathVariable Long numero) {
        service.eliminar(numero);
    }
}
