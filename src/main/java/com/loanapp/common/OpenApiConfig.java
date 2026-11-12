package com.loanapp.common;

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
                .version("modular monolith")
                .description("One app, two modules: users and loan applications. "
                        + "A loan application is approved or rejected the moment it is created."));
    }
}
