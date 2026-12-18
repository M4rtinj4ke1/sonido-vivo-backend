package cl.sonidovivo.usuarios.service;

import cl.sonidovivo.usuarios.dto.AuthDtos.AuthResponse;
import cl.sonidovivo.usuarios.dto.AuthDtos.LoginRequest;
import cl.sonidovivo.usuarios.dto.AuthDtos.RegistroRequest;
import cl.sonidovivo.usuarios.dto.UsuarioDTO;
import cl.sonidovivo.usuarios.dto.UsuarioDtos.UsuarioRequest;
import cl.sonidovivo.usuarios.exception.Excepciones;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.UsuarioRepository;
import cl.sonidovivo.usuarios.security.Roles;
import cl.sonidovivo.usuarios.security.TokenService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Login, registro público y renovación de tokens. */
@Service
public class AuthService {

    private static final String CREDENCIALES_INVALIDAS = "Correo o contraseña incorrectos.";

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final UsuarioService usuarioService;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, TokenService tokens,
                       UsuarioService usuarioService) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.tokens = tokens;
        this.usuarioService = usuarioService;
    }

    /**
     * Compara la clave con el hash BCrypt. El mensaje es el mismo si falla el correo o la clave,
     * para no revelar qué correos están registrados.
     */
    @Transactional
    public AuthResponse login(LoginRequest req) {
        Usuario usuario = usuarios.findByCorreoIgnoreCase(req.correo().trim())
                .orElseThrow(() -> new Excepciones.NoAutorizado(CREDENCIALES_INVALIDAS));
        if (!encoder.matches(req.clave(), usuario.getClaveHash())) {
            throw new Excepciones.NoAutorizado(CREDENCIALES_INVALIDAS);
        }
        if (!usuario.isActivo()) {
            throw new Excepciones.Prohibido("Tu cuenta está desactivada. Contacta al administrador.");
        }
        return respuesta(usuario);
    }

    /** Registro desde la tienda: el rol siempre es Cliente (no se puede elegir). */
    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        UsuarioRequest datos = new UsuarioRequest(req.run(), req.nombre(), req.apellidos(), req.correo(), req.clave(),
                req.telefono(), req.region(), req.comuna(), req.direccion(), Roles.CLIENTE, true, req.fechaNacimiento());
        Usuario creado = usuarioService.crearEntidad(datos);
        return respuesta(creado);
    }

    /**
     * Renovación: consume el refresh token (queda revocado) y entrega un par nuevo (rotación).
     * Se vuelve a revisar al usuario: si fue desactivado no puede seguir entrando.
     */
    @Transactional(noRollbackFor = Excepciones.NoAutorizado.class)
    public AuthResponse renovar(String refreshToken) {
        Usuario usuario = tokens.consumirRefresh(refreshToken);
        if (!usuario.isActivo()) {
            tokens.revocarTodos(usuario);
            throw new Excepciones.NoAutorizado("La sesión ya no es válida. Vuelve a iniciar sesión.");
        }
        return respuesta(usuario);
    }

    /** Cerrar sesión: el refresh token deja de servir aunque alguien lo haya copiado. */
    @Transactional
    public void cerrarSesion(String refreshToken) {
        tokens.revocar(refreshToken);
    }

    private AuthResponse respuesta(Usuario usuario) {
        return new AuthResponse(tokens.generarAccess(usuario), tokens.crearRefresh(usuario), "Bearer",
                tokens.segundosAccess(), UsuarioDTO.de(usuario));
    }
}
