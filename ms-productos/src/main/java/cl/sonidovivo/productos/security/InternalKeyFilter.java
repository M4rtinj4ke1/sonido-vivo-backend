package cl.sonidovivo.productos.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Autentica las llamadas servicio-a-servicio (ms-pedidos -> ms-productos) en /api/v1/internal/**.
 * ms-pedidos envía el header X-Internal-Key con la clave compartida (variable INTERNAL_KEY).
 * Así un cliente no puede descontar o reponer stock llamando directamente a estas rutas.
 */
public class InternalKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Internal-Key";
    public static final String ROL_INTERNO = "ROLE_INTERNO";

    private final byte[] clave;

    public InternalKeyFilter(String clave) {
        this.clave = clave.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/v1/internal/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String enviada = request.getHeader(HEADER);
        // MessageDigest.isEqual compara en tiempo constante (no filtra información por tiempos de respuesta)
        if (enviada != null && MessageDigest.isEqual(clave, enviada.getBytes(StandardCharsets.UTF_8))) {
            var auth = new UsernamePasswordAuthenticationToken("ms-pedidos", null,
                    List.of(new SimpleGrantedAuthority(ROL_INTERNO)));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        chain.doFilter(request, response);
    }
}
