package com.loanapp.userclient;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Builds the HTTP client for user-service once, in one place.
 *
 * RestClient.Builder is provided by Spring Boot, already set up with the app's Jackson settings.
 * The timeouts matter: without them, a hanging user-service would make every loan request hang too.
 */
@Configuration
public class UserClientConfig {

    @Bean
    public RestClient userServiceRestClient(RestClient.Builder builder,
                                            @Value("${user-service.base-url}") String baseUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        return builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
