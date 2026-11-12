package com.loanapp.user;

import com.jayway.jsonpath.JsonPath;
import com.loanapp.loanapplication.LoanApplicationRepository;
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

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test: the whole app (controller, validation, service, JPA) against the MySQL
 * database loan_app_test. MockMvc sends the requests without starting a real web server.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserApiIntegrationTest {

    private static final String ASHA = """
            {"fullName": "Asha Rao", "email": "asha@mail.com", "phone": "9876543210",
             "monthlyIncome": 50000.00,
             "address": {"line": "12 MG Road", "city": "Bengaluru", "state": "Karnataka", "pincode": "560001"}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    private LoanApplicationRepository loanApplications;

    @BeforeEach
    void startWithNoUsers() {
        // Every test starts with empty tables; the loan tests share this database.
        loanApplications.deleteAll();
        repository.deleteAll();
    }

    @Test
    void createReturns201AndTheUserCanBeReadBack() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("asha@mail.com"))
                .andExpect(jsonPath("$.address.city").value("Bengaluru"))
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();

        mockMvc.perform(get(created.getResponse().getHeader("Location")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"))
                .andExpect(jsonPath("$.monthlyIncome").value(50000.00));
    }

    @Test
    void invalidFieldsReturn400WithOneMessagePerField() throws Exception {
        String bad = """
                {"fullName": "", "email": "not-an-email", "phone": "12345", "monthlyIncome": -1,
                 "address": {"line": "x", "city": "y", "state": "z", "pincode": "5600"}}
                """;

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", hasItem("fullName: is required")))
                .andExpect(jsonPath("$.errors", hasItem("email: must be a valid email address")))
                .andExpect(jsonPath("$.errors", hasItem("monthlyIncome: cannot be negative")))
                .andExpect(jsonPath("$.errors", hasItem("address.pincode: must be 6 digits")));
    }

    @Test
    void theSameEmailInAnotherCaseReturns409() throws Exception {
        createAsha();

        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content(ASHA.replace("asha@mail.com", "ASHA@Mail.com")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate email"));
    }

    @Test
    void anUnknownUserReturns404() throws Exception {
        mockMvc.perform(get("/api/users/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void anUpdateChangesTheUserAndAnOldVersionIsRefused() throws Exception {
        long id = createAsha();
        String update = ASHA.replace("{\"fullName\": \"Asha Rao\"", "{\"version\": 0, \"fullName\": \"Asha R\"");

        mockMvc.perform(put("/api/users/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha R"))
                .andExpect(jsonPath("$.version").value(1));

        // Someone who still has version 0 tries again: refused, not silently overwritten.
        mockMvc.perform(put("/api/users/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict());
    }

    @Test
    void aDeletedUserIsGone() throws Exception {
        long id = createAsha();

        mockMvc.perform(delete("/api/users/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/users/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/users/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void usersComeBackOnePageAtATime() throws Exception {
        createAsha();
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                .content(ASHA.replace("asha@mail.com", "ravi@mail.com"))).andExpect(status().isCreated());
        mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                .content(ASHA.replace("asha@mail.com", "mira@mail.com"))).andExpect(status().isCreated());

        mockMvc.perform(get("/api/users").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    private long createAsha() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
