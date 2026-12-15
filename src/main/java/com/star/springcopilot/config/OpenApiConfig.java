package com.star.springcopilot.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Title and description shown at the top of Swagger UI, and its Authorize button, which signs in with Keycloak. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI classroomOpenApi(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer) {
        String endpoints = issuer + "/protocol/openid-connect";
        return new OpenAPI()
                .info(new Info()
                        .title("Classroom API")
                        .version("v1")
                        .description("Teachers, students, classes, and the subject and class teachers assigned to each class. "
                                + "Sign in with Authorize: viewers can read, admins can also make changes."))
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                                .authorizationUrl(endpoints + "/auth")
                                .tokenUrl(endpoints + "/token")
                                .scopes(new Scopes().addString("openid", "Sign in"))))))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}
