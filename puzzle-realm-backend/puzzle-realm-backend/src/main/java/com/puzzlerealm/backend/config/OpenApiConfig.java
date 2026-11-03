package com.puzzlerealm.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.StringSchema;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "Puzzle Realm REST API", version = "v1",
        description = "Backend services for CODEBREAK, Word Scramble, and Fish Rescue. "
                + "Private operations use the server-side JSESSIONID cookie. Obtain XSRF-TOKEN from GET /api/v1/auth/csrf, "
                + "then send its value in the X-XSRF-TOKEN header for POST, PUT, PATCH, and DELETE requests."))
@SecurityScheme(name = "sessionCookie", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.COOKIE,
        paramName = "JSESSIONID", description = "Server-side session established by POST /api/v1/auth/login.")
public class OpenApiConfig {
    @Bean OpenAPI puzzleRealmOpenApi() {
        return new OpenAPI().components(new Components().addSchemas("ApiError",
                new StringSchema().description("RFC 9457 Problem Detail response with a machine-readable code.")));
    }
}
