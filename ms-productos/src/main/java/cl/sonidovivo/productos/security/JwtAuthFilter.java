package cl.sonidovivo.productos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro que se ejecuta una vez por petición:
 * 1. Lee el header "Authorization: Bearer <token>".
 * 2. Valida firma y expiración con {@link JwtValidator}.
 * 3. Si el token es de tipo "access", registra al usuario y su rol en el SecurityContext.
 * Si el token no es válido la petición sigue como anónima y Spring Security
 * responde 401 cuando la ruta lo exige.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String ATRIBUTO_ERROR = "jwt_error";

    private final JwtValidator validator;

    public JwtAuthFilter(JwtValidator validator) {
        this.validator = validator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Claims claims = validator.validar(header.substring(7));
                if (!JwtValidator.TIPO_ACCESS.equals(claims.get("tipo", String.class))) {
                    throw new JwtException("El token no es de acceso");
                }
                UsuarioAutenticado usuario = new UsuarioAutenticado(
                        claims.getSubject(),
                        claims.get("run", String.class),
                        claims.get("nombre", String.class),
                        claims.get("rol", String.class));
                var autenticacion = new UsernamePasswordAuthenticationToken(
                        usuario, null, List.of(new SimpleGrantedAuthority(Roles.authority(usuario.rol()))));
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
                request.setAttribute(ATRIBUTO_ERROR, "El token es inválido o expiró.");
            }
        }
        chain.doFilter(request, response);
    }
}
