package com.loanapp.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The title and description shown at the top of Swagger UI.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI notificationOpenApi() {
        return new OpenAPI().info(new Info()
                .title("notification-service")
                .version("kafka")
                .description("Notifications created from loan status events on the Kafka topic loan-status-changed."));
    }
}
