package com.workdesk.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures Springdoc OpenAPI / Swagger UI metadata and JWT Bearer authentication.
 */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI workdeskOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("WORKDESK – Support Ticket Management System API")
                        .description("REST API for employee support ticket creation, assignment, status workflows, audit history, and role-scoped dashboard analytics.")
                        .version("v1.0.0")
                        .contact(new Contact().name("WORKDESK Backend Team")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME, new SecurityScheme()
                                .name(SECURITY_SCHEME_NAME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Supply a valid JWT access token obtained from POST /api/v1/auth/login")));
    }
}
