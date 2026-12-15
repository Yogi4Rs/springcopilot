package com.star.springcopilot.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Title and description shown at the top of Swagger UI. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI classroomOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Classroom API")
                .version("v1")
                .description("Teachers, students, classes, and the subject and class teachers assigned to each class."));
    }
}
