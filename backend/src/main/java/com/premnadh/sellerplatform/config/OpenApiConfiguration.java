package com.premnadh.sellerplatform.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    public OpenAPI sellerPlatformOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("E-commerce Seller Management Platform API")
                        .version("v1")
                        .description("""
                                REST API for seller registration and authentication,
                                product catalogue management, inventory operations,
                                order workflows and seller analytics.

                                Protected endpoints use a JWT bearer access token.
                                Seller-scoped operations derive the seller identity
                                from the authenticated token.
                                """))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste the seller access token returned by the login endpoint.")
                        )
                );
    }
}
