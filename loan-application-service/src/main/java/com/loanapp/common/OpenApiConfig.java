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
                .title("loan-application-service")
                .version("microservices")
                .description("Loan applications, approved or rejected the moment they are created. "
                        + "User details come from user-service (port 8083) over REST."));
    }
}
