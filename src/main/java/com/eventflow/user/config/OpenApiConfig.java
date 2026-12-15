package com.eventflow.user.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI userServiceOpenAPI() {

    return new OpenAPI()
      .info(new Info()
        .title("EventFlow User Service API")
        .version("1.0")
        .description("""
          REST API for user registration,
          authentication, profile management
          and JWKS public key distribution.
          """))
      .components(new Components()
        .addSecuritySchemes(
          "bearerAuth",
          new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme("bearer")
            .bearerFormat("JWT")
            .description("""
              Obtain an RS256 JWT
              using POST /api/auth/login.
              """)
        ));
  }
}