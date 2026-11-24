package cl.sonidovivo.pedidos.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Swagger UI: http://localhost:8083/swagger-ui.html (botón "Authorize" para pegar el token). */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Sonido Vivo - ms-pedidos",
        version = "v1",
        description = "Pedidos de la tienda online: compra, seguimiento del estado de envío y resumen de ventas."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
