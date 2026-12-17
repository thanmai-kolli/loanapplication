package com.loanapp.user;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The user profile cache. The test profile keeps the cache in memory instead of Redis, but the
 * @Cacheable / @CacheEvict rules being tested are exactly the ones used with Redis.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserCacheTest {

    private static final String ASHA = """
            {"fullName": "Asha Rao", "email": "asha.cache@mail.com", "phone": "9876543210",
             "monthlyIncome": 50000.00,
             "address": {"line": "12 MG Road", "city": "Bengaluru", "state": "Karnataka", "pincode": "560001"}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void startEmpty() {
        repository.deleteAll();
        users().clear();
    }

    @Test
    void theSecondReadComesFromTheCacheNotFromMySql() throws Exception {
        long id = createAsha();
        assertThat(users().get(id)).as("creating a user doesn't cache it").isNull();

        mockMvc.perform(get("/api/users/" + id)).andExpect(status().isOk());
        assertThat(users().get(id)).as("the first read caches it").isNotNull();

        // Change the row behind the service's back. If the next GET went to MySQL it would see this.
        jdbc.update("UPDATE users SET full_name = ? WHERE id = ?", "Changed In MySQL", id);

        mockMvc.perform(get("/api/users/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha Rao"));
    }

    @Test
    void anUpdateRemovesTheCachedCopySoTheNextReadIsFresh() throws Exception {
        long id = createAsha();
        mockMvc.perform(get("/api/users/" + id)).andExpect(status().isOk());

        String update = ASHA.replace("{\"fullName\": \"Asha Rao\"", "{\"version\": 0, \"fullName\": \"Asha R\"");
        mockMvc.perform(put("/api/users/" + id).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk());
        assertThat(users().get(id)).isNull();

        mockMvc.perform(get("/api/users/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Asha R"))
                .andExpect(jsonPath("$.version").value(1));
    }

    @Test
    void aDeleteRemovesTheCachedCopyAndUnknownUsersAreNeverCached() throws Exception {
        long id = createAsha();
        mockMvc.perform(get("/api/users/" + id)).andExpect(status().isOk());

        mockMvc.perform(delete("/api/users/" + id)).andExpect(status().isNoContent());
        assertThat(users().get(id)).isNull();

        mockMvc.perform(get("/api/users/" + id)).andExpect(status().isNotFound());
        assertThat(users().get(id)).as("a 404 is not cached").isNull();
    }

    private Cache users() {
        return cacheManager.getCache(UserCacheConfig.USERS);
    }

    private long createAsha() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON).content(ASHA))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
