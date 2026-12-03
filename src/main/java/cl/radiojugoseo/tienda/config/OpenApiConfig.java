package cl.radiojugoseo.tienda.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springdoc.core.customizers.OpenApiCustomizer;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI tiendaOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("RadioJugoseo - API de Tienda")
                        .version("1.0.0")
                        .description(
                            "API REST para la gestion de productos, "
                            + "carritos y pedidos de RadioJugoseo. "
                            + "Integra persistencia MySQL, autenticacion "
                            + "JWT y autorizacion por roles."
                        ))
                .components(new Components()
                        .addSecuritySchemes(
                            "bearerAuth",
                            new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                        ))
                .addSecurityItem(
                    new SecurityRequirement().addList("bearerAuth")
                );
    }

    @Bean
    public OpenApiCustomizer catalogoPublico() {
        return api -> {
            if (api.getPaths() != null) {
                api.getPaths().forEach((ruta, operaciones) -> {
                    if (ruta.startsWith("/api/v1/productos")
                            && operaciones.getGet() != null) {
                        operaciones.getGet().setSecurity(List.of());
                    }
                });
            }
        };
    }
}