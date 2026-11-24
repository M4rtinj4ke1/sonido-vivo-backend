package cl.sonidovivo.usuarios.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger UI: http://localhost:8081/swagger-ui.html (botón "Authorize" para pegar el token). */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Sonido Vivo - ms-usuarios",
        version = "v1",
        description = "Autenticación con JWT (login, registro, renovación de token) y administración de usuarios y roles."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
