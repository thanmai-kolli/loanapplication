package com.loanapp.loanapplication;

import com.jayway.jsonpath.JsonPath;
import com.loanapp.user.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The two modules working together through HTTP: users are created with the user API,
 * then loan applications are made for them.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoanApplicationApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoanApplicationRepository loanApplications;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void startEmpty() {
        loanApplications.deleteAll();
        users.deleteAll();
    }

    @Test
    void anAffordableLoanIsApprovedAndCanBeReadBack() throws Exception {
        long userId = createUser("asha@mail.com", "50000");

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
        long userId = createUser("ravi@mail.com", "50000");

        apply(userId, "2500000", 60, "HOME")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason").value(containsString("40 times")));
    }

    @Test
    void aLoanForAnUnknownUserReturns404() throws Exception {
        apply(999999, "100000", 12, "PERSONAL")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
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
        long asha = createUser("asha@mail.com", "50000");
        long ravi = createUser("ravi@mail.com", "80000");
        apply(asha, "100000", 12, "EDUCATION").andExpect(status().isCreated());
        apply(asha, "200000", 24, "CAR").andExpect(status().isCreated());
        apply(ravi, "300000", 36, "HOME").andExpect(status().isCreated());

        mockMvc.perform(get("/api/loan-applications").param("userId", String.valueOf(asha)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void aUserWithLoanApplicationsCannotBeDeleted() throws Exception {
        long userId = createUser("asha@mail.com", "50000");
        apply(userId, "100000", 12, "PERSONAL").andExpect(status().isCreated());

        mockMvc.perform(delete("/api/users/" + userId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("User has loan applications"));

        // The delete was rolled back: the user is still there.
        mockMvc.perform(get("/api/users/" + userId)).andExpect(status().isOk());
    }

    @Test
    void anUnknownLoanApplicationReturns404() throws Exception {
        mockMvc.perform(get("/api/loan-applications/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Loan application not found"));
    }

    private long createUser(String email, String monthlyIncome) throws Exception {
        String body = """
                {"fullName": "Test User", "email": "%s", "phone": "9876543210", "monthlyIncome": %s,
                 "address": {"line": "12 MG Road", "city": "Bengaluru", "state": "Karnataka", "pincode": "560001"}}
                """.formatted(email, monthlyIncome);
        MvcResult created = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();
    }

    private ResultActions apply(long userId, String amount, int tenureMonths, String purpose) throws Exception {
        String body = """
                {"userId": %d, "amount": %s, "tenureMonths": %d, "purpose": "%s"}
                """.formatted(userId, amount, tenureMonths, purpose);
        return mockMvc.perform(post("/api/loan-applications").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
