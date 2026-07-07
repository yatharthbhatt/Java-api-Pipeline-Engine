package com.enterprise.pipeline.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        final String securitySchemeName = "Bearer JWT";
        return new OpenAPI()
                .info(new Info()
                        .title("Enterprise API & Pipeline Management")
                        .version("1.0.0")
                        .description("Unified API Gateway and Asynchronous Pipeline Engine with real-time monitoring. "
                                + "Authenticate via /api/auth/login to receive a JWT token, then use it in the Authorization header.")
                        .contact(new Contact()
                                .name("Enterprise Pipeline Team")
                                .email("admin@enterprise.com")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter your JWT token obtained from /api/auth/login")));
    }
}
