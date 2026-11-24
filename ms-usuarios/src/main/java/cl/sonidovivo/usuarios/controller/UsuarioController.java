package cl.sonidovivo.usuarios.controller;

import cl.sonidovivo.usuarios.dto.UsuarioDTO;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.EstadoRequest;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.PerfilRequest;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.UsuarioRequest;
import cl.sonidovivo.usuarios.security.UsuarioAutenticado;
import cl.sonidovivo.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD de usuarios. Todo el recurso es solo para Administrador (SecurityConfig + @PreAuthorize),
 * excepto /me, que cualquier usuario autenticado usa para ver y editar su propio perfil.
 */
@RestController
@RequestMapping("/api/v1/usuarios")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Usuarios", description = "Administración de usuarios y roles (solo Administrador)")
public class UsuarioController {

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    @GetMapping("/me")
    @Operation(summary = "Ver mi perfil")
    public UsuarioDTO miPerfil(@AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.obtenerPorCorreo(actual.correo());
    }

    @PutMapping("/me")
    @Operation(summary = "Actualizar mi perfil", description = "No permite cambiar rol, RUN ni correo. Clave vacía = se mantiene.")
    public UsuarioDTO actualizarMiPerfil(@AuthenticationPrincipal UsuarioAutenticado actual,
                                         @Valid @RequestBody PerfilRequest req) {
        return service.actualizarPerfil(actual.correo(), req);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Listar usuarios")
    public List<UsuarioDTO> listar() {
        return service.listar();
    }

    @GetMapping("/{run}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Obtener un usuario por RUN")
    public UsuarioDTO obtener(@PathVariable String run) {
        return service.obtener(run);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Crear usuario", description = "El administrador puede asignar cualquier rol.")
    public UsuarioDTO crear(@Valid @RequestBody UsuarioRequest req) {
        return service.crear(req);
    }

    @PutMapping("/{run}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Editar usuario", description = "Permite cambiar datos, rol y estado. Clave vacía = se mantiene.")
    public UsuarioDTO actualizar(@PathVariable String run, @Valid @RequestBody UsuarioRequest req,
                                 @AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.actualizar(run, req, actual.correo());
    }

    @PatchMapping("/{run}/estado")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Activar o desactivar un usuario")
    public UsuarioDTO cambiarEstado(@PathVariable String run, @Valid @RequestBody EstadoRequest req,
                                    @AuthenticationPrincipal UsuarioAutenticado actual) {
        return service.cambiarEstado(run, req.activo(), actual.correo());
    }

    @DeleteMapping("/{run}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    @Operation(summary = "Eliminar usuario")
    public void eliminar(@PathVariable String run, @AuthenticationPrincipal UsuarioAutenticado actual) {
        service.eliminar(run, actual.correo());
    }
}
