package cl.sonidovivo.productos.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger UI: http://localhost:8082/swagger-ui.html (botón "Authorize" para pegar el token). */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Sonido Vivo - ms-productos",
        version = "v1",
        description = "Catálogo de productos, categorías, ofertas y control de stock."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
