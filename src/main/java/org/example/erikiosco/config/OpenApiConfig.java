package org.example.erikiosco.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentación en /swagger-ui.html. Para probar endpoints protegidos: hacer login en
 * POST /usuarios/login, copiar el token y pegarlo en el botón "Authorize".
 */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "token";

    @Bean
    public OpenAPI erikioscoOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("EriKiosco API")
                        .version("1.0")
                        .description("Gestión de un kiosco: productos, proveedores, compras, ventas, caja y reportes."))
                .components(new Components().addSecuritySchemes(ESQUEMA, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
