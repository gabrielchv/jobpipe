package dev.gazerah.jobpipe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The dashboard stats cache.
 *
 * `@Cacheable("stats")` with no explicit key keys on the method arguments, and
 * the only argument is the `UserPrincipal` Spring Security builds per request.
 * That class has no `equals`/`hashCode`, so every request produced a distinct
 * key: the cache never hit, while still storing one entry per request for a
 * minute.
 *
 * "Is it cached?" is observable from outside: write a row straight to the
 * database behind the service's back, and a working cache does not see it.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class StatsCacheTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    private String email;

    @BeforeEach
    void setUp() {
        email = "cache-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    @Test
    @DisplayName("a second stats read within the window is served from the cache")
    void repeatedStatsReadIsCached() throws Exception {
        String token = signupWithApplication();

        readStats(token).andExpect(jsonPath("$.total").value(1));

        // Insert behind the cached call's back; a working cache does not see it.
        insertStaleApplication(ownerId());

        readStats(token).andExpect(jsonPath("$.total").value(1));

        // The row is really there — this endpoint is not cached.
        mockMvc.perform(get("/api/applications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("logging contact invalidates the cached counts")
    void touchContactEvictsTheCache() throws Exception {
        // `touchContact` moves `lastContactAt`, which is exactly what
        // `needsFollowUp` counts. It carried no @CacheEvict, so once the key was
        // fixed the dashboard would have shown pre-contact numbers for the rest
        // of the minute — a stale-count bug the broken key had been masking.
        String token = signup();
        Long id = insertStaleApplication(ownerId());

        readStats(token).andExpect(jsonPath("$.needsFollowUp").value(1));

        mockMvc.perform(post("/api/applications/" + id + "/contact")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk());

        readStats(token).andExpect(jsonPath("$.needsFollowUp").value(0));
    }

    @Test
    @DisplayName("an added note also invalidates the cached counts")
    void addNoteEvictsTheCache() throws Exception {
        String token = signup();
        Long id = insertStaleApplication(ownerId());

        readStats(token).andExpect(jsonPath("$.total").value(1));

        mockMvc.perform(post("/api/applications/" + id + "/notes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Called the recruiter\"}"))
                .andExpect(status().isCreated());

        // The note itself does not change the numbers, but the eviction is part of
        // the same contract: every mutation of an application invalidates stats.
        insertStaleApplication(ownerId());
        readStats(token).andExpect(jsonPath("$.total").value(2));
    }

    private ResultActions readStats(String token) throws Exception {
        return mockMvc.perform(get("/api/stats").header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    private Long ownerId() {
        return jdbc.queryForObject("select id from users where email = ?", Long.class, email);
    }

    /** Inserts an application older than the stale window, bypassing the service. */
    private Long insertStaleApplication(Long userId) {
        return jdbc.queryForObject("""
                insert into job_application (user_id, company, role, status, applied_at, created_at, updated_at)
                values (?, 'Inserted', 'Behind the cache', 'APPLIED', now() - interval '30 days', now(), now())
                returning id
                """, Long.class, userId);
    }

    private String signupWithApplication() throws Exception {
        String token = signup();
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"role\":\"Engineer\"}"))
                .andExpect(status().isCreated());
        return token;
    }

    private String signup() throws Exception {
        String body = "{\"fullName\":\"Gabriel\",\"email\":\"" + email + "\",\"password\":\"password123\"}";
        ResultActions actions = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        JsonNode json = objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
