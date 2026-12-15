package com.loanapp.userclient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

/**
 * UserLookup over HTTP: GET {user-service}/api/users/{id}.
 *
 *   200          -> the user
 *   404          -> Optional.empty() (the loan service then answers 404 "User not found")
 *   can't connect, timeout, 5xx or other error -> UserServiceUnavailableException (503)
 */
@Component
public class RestUserLookup implements UserLookup {

    private static final Logger log = LoggerFactory.getLogger(RestUserLookup.class);

    private final RestClient restClient;

    public RestUserLookup(RestClient userServiceRestClient) {
        this.restClient = userServiceRestClient;
    }

    @Override
    public Optional<UserSummary> findUser(long userId) {
        try {
            UserSummary user = restClient.get()
                    .uri("/api/users/{id}", userId)
                    .retrieve()
                    .body(UserSummary.class);
            return Optional.ofNullable(user);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (ResourceAccessException e) {
            // Connection refused (user-service not running) or a timeout.
            log.warn("user-service could not be reached: {}", e.getMessage());
            throw new UserServiceUnavailableException("User service is not reachable. Try again later.", e);
        } catch (RestClientException e) {
            // Any other error status (for example 500) or an unreadable response.
            log.warn("user-service call failed: {}", e.getMessage());
            throw new UserServiceUnavailableException("User service returned an error. Try again later.", e);
        }
    }
}
