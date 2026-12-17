package com.loanapp.loanapplication;

import com.loanapp.events.LoanEventPublisher;
import com.loanapp.events.LoanStatusChangedEvent;
import com.loanapp.userclient.UserLookup;
import com.loanapp.userclient.UserServiceUnavailableException;
import com.loanapp.userclient.UserSummary;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The loan service's API with MySQL, but WITHOUT user-service and Kafka: @MockitoBean replaces the
 * real UserLookup (the HTTP client) and LoanEventPublisher (Kafka) with fakes. So these tests run
 * even when user-service and Kafka aren't started. RestUserLookupTest tests the HTTP client and
 * KafkaLoanEventPublisherTest tests the Kafka publishing on their own.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoanApplicationApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoanApplicationRepository loanApplications;

    @MockitoBean
    private UserLookup userLookup;

    @MockitoBean
    private LoanEventPublisher eventPublisher;

    @BeforeEach
    void startEmpty() {
        loanApplications.deleteAll();
    }

    @Test
    void eachDecisionIsPublishedAsAnEvent() throws Exception {
        long userId = givenUser(1, "50000");

        MvcResult created = apply(userId, "1000000", 60, "CAR")
                .andExpect(status().isCreated())
                .andReturn();

        ArgumentCaptor<LoanStatusChangedEvent> sent = ArgumentCaptor.forClass(LoanStatusChangedEvent.class);
        verify(eventPublisher).publish(sent.capture());
        LoanStatusChangedEvent event = sent.getValue();
        assertThat(event.eventId()).isNotBlank();
        assertThat(event.loanApplicationId()).isNotNull();
        assertThat(created.getResponse().getHeader("Location")).endsWith("/" + event.loanApplicationId());
        assertThat(event.userId()).isEqualTo(userId);
        assertThat(event.applicantName()).isEqualTo("Test User");
        assertThat(event.status()).isEqualTo("APPROVED");
        assertThat(event.monthlyEmi()).isEqualByComparingTo("21493.90");
    }

    @Test
    void anAffordableLoanIsApprovedAndCanBeReadBack() throws Exception {
        long userId = givenUser(1, "50000");

        MvcResult created = apply(userId, "1000000", 60, "CAR")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.annualInterestRate").value(10.5))
                .andExpect(jsonPath("$.decisionReason").value(containsString("43.0%")))
                .andReturn();

        mockMvc.perform(get(created.getResponse().getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.purpose").value("CAR"))
                .andExpect(jsonPath("$.tenureMonths").value(60));
    }

    @Test
    void aLoanTooBigForTheIncomeIsSavedAsRejected() throws Exception {
        long userId = givenUser(2, "50000");

        apply(userId, "2500000", 60, "HOME")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason").value(containsString("40 times")));
    }

    @Test
    void aLoanForAnUnknownUserReturns404() throws Exception {
        // Not stubbed: a Mockito mock returns Optional.empty(), just like RestUserLookup after a 404.
        apply(999999, "100000", 12, "PERSONAL")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void whenUserServiceIsDownTheAnswerIs503AndNothingIsSaved() throws Exception {
        when(userLookup.findUser(anyLong())).thenThrow(
                new UserServiceUnavailableException("User service is not reachable. Try again later.", null));

        apply(1, "100000", 12, "PERSONAL")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("User service unavailable"));

        mockMvc.perform(get("/api/loan-applications"))
                .andExpect(jsonPath("$.totalElements").value(0));
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void invalidLoanFieldsReturn400() throws Exception {
        String bad = """
                {"userId": 1, "amount": 500, "tenureMonths": 400}
                """;

        mockMvc.perform(post("/api/loan-applications").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("amount: must be at least 10000")))
                .andExpect(jsonPath("$.errors", hasItem("tenureMonths: must be at most 360 months")))
                .andExpect(jsonPath("$.errors", hasItem("purpose: is required: HOME, CAR, EDUCATION or PERSONAL")));
    }

    @Test
    void applicationsCanBeListedForOneUser() throws Exception {
        long asha = givenUser(1, "50000");
        long ravi = givenUser(2, "80000");
        apply(asha, "100000", 12, "EDUCATION").andExpect(status().isCreated());
        apply(asha, "200000", 24, "CAR").andExpect(status().isCreated());
        apply(ravi, "300000", 36, "HOME").andExpect(status().isCreated());

        mockMvc.perform(get("/api/loan-applications").param("userId", String.valueOf(asha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void anUnknownLoanApplicationReturns404() throws Exception {
        mockMvc.perform(get("/api/loan-applications/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Loan application not found"));
    }

    // Tell the fake UserLookup about a user, as if user-service had them.
    private long givenUser(long id, String monthlyIncome) {
        when(userLookup.findUser(id)).thenReturn(Optional.of(new UserSummary(id, "Test User", new BigDecimal(monthlyIncome))));
        return id;
    }

    private ResultActions apply(long userId, String amount, int tenureMonths, String purpose) throws Exception {
        String body = """
                {"userId": %d, "amount": %s, "tenureMonths": %d, "purpose": "%s"}
                """.formatted(userId, amount, tenureMonths, purpose);
        return mockMvc.perform(post("/api/loan-applications").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
