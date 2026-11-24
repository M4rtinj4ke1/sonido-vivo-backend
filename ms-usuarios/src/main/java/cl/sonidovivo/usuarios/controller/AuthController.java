package cl.sonidovivo.usuarios.controller;

import cl.sonidovivo.usuarios.dto.AuthDtos.AuthResponse;
import cl.sonidovivo.usuarios.dto.AuthDtos.LoginRequest;
import cl.sonidovivo.usuarios.dto.AuthDtos.RefreshRequest;
import cl.sonidovivo.usuarios.dto.AuthDtos.RegistroRequest;
import cl.sonidovivo.usuarios.dto.UsuarioDTO;
import cl.sonidovivo.usuarios.security.UsuarioAutenticado;
import cl.sonidovivo.usuarios.service.AuthService;
import cl.sonidovivo.usuarios.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Login, registro, renovación de tokens y cierre de sesión")
public class AuthController {

    private final AuthService authService;
    private final UsuarioService usuarioService;

    public AuthController(AuthService authService, UsuarioService usuarioService) {
        this.authService = authService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Devuelve accessToken (15 min) y refreshToken (7 días).")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrar un cliente", description = "Crea una cuenta con rol Cliente y deja la sesión iniciada.")
    public AuthResponse registro(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar tokens", description = "Recibe el refreshToken y entrega un par de tokens nuevo.")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return authService.renovar(req.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cerrar sesión", description = "Revoca el refreshToken: ya no sirve para renovar la sesión.")
    public void logout(@Valid @RequestBody RefreshRequest req) {
        authService.cerrarSesion(req.refreshToken());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Usuario de la sesión actual", description = "Sirve para validar el token al recargar la página.")
    public UsuarioDTO me(@AuthenticationPrincipal UsuarioAutenticado actual) {
        return usuarioService.obtenerPorCorreo(actual.correo());
    }
}
