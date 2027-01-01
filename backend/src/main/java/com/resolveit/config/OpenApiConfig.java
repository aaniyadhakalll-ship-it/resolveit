package com.resolveit.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger / OpenAPI documentation settings. Visit http://localhost:8080/swagger-ui.html,
 * log in via POST /api/auth/login, click "Authorize" and paste the token to try any endpoint.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "ResolveIT API",
                version = "1.0",
                description = "IT incident management: tickets, lifecycle, priority classification, audit history and reporting."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {
}
