package com.loanapp.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// The title and description shown at the top of Swagger UI.
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI loanAppOpenApi() {
        return new OpenAPI().info(new Info()
                .title("LoanApplication API")
                .version("step 1")
                .description("Step 1: user management (create, read, list, update, delete) with MySQL."));
    }
}
