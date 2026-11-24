package cl.sonidovivo.productos.config;

import cl.sonidovivo.productos.security.InternalKeyFilter;
import cl.sonidovivo.productos.security.JwtAuthFilter;
import cl.sonidovivo.productos.security.JwtValidator;
import cl.sonidovivo.productos.security.RespuestasSeguridad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Seguridad de ms-productos.
 * - Sin sesiones en el servidor (STATELESS): cada petición trae su token JWT emitido por ms-usuarios.
 * - Lectura del catálogo pública; toda modificación (incluido el stock) solo Administrador.
 * - El Vendedor solo VISUALIZA (lista de productos críticos), según el Anexo 1 de la pauta.
 * - /api/v1/internal/** solo con la clave interna (llamadas desde ms-pedidos).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtValidator validator, RespuestasSeguridad respuestas,
                                           @Value("${app.internal-key}") String claveInterna) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API sin cookies de sesión: el token va en el header
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.frameOptions(f -> f.sameOrigin())) // necesario para la consola H2
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/h2-console/**").permitAll()
                        .requestMatchers("/api/v1/internal/**").hasRole("INTERNO")
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos/criticos").hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos", "/api/v1/productos/**", "/api/v1/categorias", "/api/v1/categorias/**").permitAll()
                        .requestMatchers("/api/v1/productos/**", "/api/v1/categorias/**").hasRole("ADMINISTRADOR")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint(respuestas).accessDeniedHandler(respuestas))
                .addFilterBefore(new JwtAuthFilter(validator), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new InternalKeyFilter(claveInterna), JwtAuthFilter.class);
        return http.build();
    }

    /** CORS: solo los orígenes configurados (el frontend React) pueden llamar a la API desde el navegador. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.origenes}") List<String> origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }

    /** Evita que Spring cree un usuario en memoria con clave aleatoria: aquí todo se autentica con JWT. */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("La autenticación se realiza con JWT");
        };
    }
}
