package com.example.resilient_api.application.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Capacidades API",
                description = "API reactiva para gestionar capacidades y sus tecnologías asociadas.",
                version = "v1"
        )
)
public class SwaggerConfig {
}