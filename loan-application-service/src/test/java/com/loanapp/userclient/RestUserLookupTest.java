package com.loanapp.userclient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Tests the HTTP client without running user-service: MockRestServiceServer plays user-service,
 * answering each expected request with the response the test chooses. No Spring context, no database.
 */
class RestUserLookupTest {

    private MockRestServiceServer userService;
    private RestUserLookup lookup;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://user-service");
        userService = MockRestServiceServer.bindTo(builder).build();
        lookup = new RestUserLookup(builder.build());
    }

    @Test
    void a200IsReadIntoAUserSummaryAndExtraFieldsAreIgnored() {
        userService.expect(requestTo("http://user-service/api/users/1"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id": 1, "fullName": "Asha Rao", "email": "asha@mail.com", "monthlyIncome": 50000.00,
                         "address": {"city": "Bengaluru"}, "version": 3}
                        """, MediaType.APPLICATION_JSON));

        Optional<UserSummary> user = lookup.findUser(1);

        assertThat(user).isPresent();
        assertThat(user.get().fullName()).isEqualTo("Asha Rao");
        assertThat(user.get().monthlyIncome()).isEqualByComparingTo(new BigDecimal("50000"));
        userService.verify();
    }

    @Test
    void a404MeansTheUserDoesNotExist() {
        userService.expect(requestTo("http://user-service/api/users/99"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(lookup.findUser(99)).isEmpty();
    }

    @Test
    void a500BecomesUserServiceUnavailable() {
        userService.expect(requestTo("http://user-service/api/users/1")).andRespond(withServerError());

        assertThatThrownBy(() -> lookup.findUser(1))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessageContaining("returned an error");
    }

    @Test
    void noConnectionBecomesUserServiceUnavailable() {
        userService.expect(requestTo("http://user-service/api/users/1"))
                .andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> lookup.findUser(1))
                .isInstanceOf(UserServiceUnavailableException.class)
                .hasMessageContaining("not reachable");
    }
}
