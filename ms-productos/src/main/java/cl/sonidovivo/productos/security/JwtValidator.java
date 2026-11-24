package cl.sonidovivo.productos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * Verifica la firma y la vigencia de un token JWT.
 * Todos los microservicios comparten el mismo secreto (variable JWT_SECRET),
 * así un token emitido por ms-usuarios es aceptado por ms-productos y ms-pedidos
 * sin que estos tengan que consultar a ms-usuarios en cada petición.
 */
@Component
public class JwtValidator {

    public static final String EMISOR = "sonido-vivo";
    public static final String TIPO_ACCESS = "access";

    private final SecretKey clave;

    public JwtValidator(@Value("${jwt.secret}") String secreto) {
        if (secreto == null || secreto.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("jwt.secret debe tener al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    /** Devuelve los claims si la firma, el emisor y la expiración son válidos; si no, lanza JwtException. */
    public Claims validar(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(clave)
                .requireIssuer(EMISOR)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public SecretKey getClave() {
        return clave;
    }
}
