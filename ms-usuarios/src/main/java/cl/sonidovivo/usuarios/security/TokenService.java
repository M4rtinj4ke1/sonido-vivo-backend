package cl.sonidovivo.usuarios.security;

import cl.sonidovivo.usuarios.exception.Excepciones;
import cl.sonidovivo.usuarios.model.RefreshToken;
import cl.sonidovivo.usuarios.model.Usuario;
import cl.sonidovivo.usuarios.repository.RefreshTokenRepository;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

/**
 * Emite y valida los tokens de sesión (solo ms-usuarios emite tokens).
 *
 * ACCESS TOKEN (JWT, 15 min): firmado con HMAC-SHA usando el secreto compartido jwt.secret.
 *   Lleva correo, run, nombre y rol; los 3 microservicios lo validan sin consultar la BD.
 *
 * REFRESH TOKEN (opaco, 7 días): 48 bytes aleatorios (SecureRandom), NO es un JWT.
 *   - En la BD solo se guarda su hash SHA-256.
 *   - Es de un solo uso: al renovar se revoca y se entrega uno nuevo (rotación).
 *   - Si alguien reutiliza un token ya revocado (posible robo), se revocan TODAS las sesiones del usuario.
 *   - Se revoca al cerrar sesión (POST /auth/logout).
 */
@Service
public class TokenService {

    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final String SESION_INVALIDA = "La sesión expiró. Vuelve a iniciar sesión.";

    private final JwtValidator validator;
    private final RefreshTokenRepository refreshTokens;
    private final Duration duracionAccess;
    private final Duration duracionRefresh;

    public TokenService(JwtValidator validator, RefreshTokenRepository refreshTokens,
                        @Value("${jwt.access-minutos:15}") long minutosAccess,
                        @Value("${jwt.refresh-dias:7}") long diasRefresh) {
        this.validator = validator;
        this.refreshTokens = refreshTokens;
        this.duracionAccess = Duration.ofMinutes(minutosAccess);
        this.duracionRefresh = Duration.ofDays(diasRefresh);
    }

    // ------------------------------------------------------------ access token (JWT)

    public String generarAccess(Usuario usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(JwtValidator.EMISOR)
                .subject(usuario.getCorreo())
                .claim("run", usuario.getRun())
                .claim("nombre", usuario.getNombre())
                .claim("rol", usuario.getRol().getNombre())
                .claim("tipo", JwtValidator.TIPO_ACCESS)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracionAccess)))
                .signWith(validator.getClave())
                .compact();
    }

    public long segundosAccess() {
        return duracionAccess.toSeconds();
    }

    // ------------------------------------------------------------ refresh token (opaco)

    /** Crea un refresh token nuevo, guarda su hash y devuelve el valor original (solo lo conoce el cliente). */
    @Transactional
    public String crearRefresh(Usuario usuario) {
        byte[] bytes = new byte[48];
        ALEATORIO.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.save(new RefreshToken(hash(token), usuario, Instant.now().plus(duracionRefresh)));
        return token;
    }

    /**
     * Valida y CONSUME un refresh token (queda revocado). Devuelve su dueño.
     * Lanza NoAutorizado si no existe, venció o ya fue usado.
     */
    @Transactional(noRollbackFor = Excepciones.NoAutorizado.class)
    public Usuario consumirRefresh(String token) {
        RefreshToken guardado = refreshTokens.buscarParaActualizar(hash(token))
                .orElseThrow(() -> new Excepciones.NoAutorizado(SESION_INVALIDA));
        if (guardado.isRevocado()) {
            // Reutilización de un token ya usado: se cierran todas las sesiones por seguridad
            refreshTokens.revocarTodos(guardado.getUsuario());
            throw new Excepciones.NoAutorizado(SESION_INVALIDA);
        }
        if (!guardado.esValido()) {
            throw new Excepciones.NoAutorizado(SESION_INVALIDA);
        }
        guardado.revocar();
        return guardado.getUsuario();
    }

    /** Cerrar sesión: revoca el refresh token (si existe). No falla si ya no es válido. */
    @Transactional
    public void revocar(String token) {
        refreshTokens.findByTokenHash(hash(token)).ifPresent(RefreshToken::revocar);
    }

    @Transactional
    public void revocarTodos(Usuario usuario) {
        refreshTokens.revocarTodos(usuario);
    }

    @Transactional
    public void eliminarDeUsuario(Usuario usuario) {
        refreshTokens.eliminarDeUsuario(usuario);
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no está disponible", e);
        }
    }
}
