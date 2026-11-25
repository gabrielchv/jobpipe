package dev.gazerah.jobpipe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A malformed request is the client's mistake, and the status code should say so.
 *
 * Both cases below used to fall through to the catch-all `Exception` handler and
 * come back as 500 — the client was told the server broke, retried, and broke
 * nothing. It also made a real outage indistinguishable from someone poking the
 * API with curl, which matters when the 500 rate is what an alert watches.
 */
@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class MalformedRequestTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        email = "bad-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        token = signup();
    }

    @Test
    @DisplayName("malformed JSON is a 400, not a 500")
    void malformedJsonIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": ")) // truncated
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    @DisplayName("a JSON body of the wrong shape is a 400, not a 500")
    void wrongBodyShapeIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("an unknown enum value is a 400, not a 500")
    void unknownEnumValueIsBadRequest() throws Exception {
        Long id = createApplication();

        mockMvc.perform(patch("/api/applications/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIRED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5"})
    @DisplayName("a non-numeric id is a 400, not a 500")
    void nonNumericIdIsBadRequest(String id) throws Exception {
        mockMvc.perform(patch("/api/applications/{id}/status", id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SCREENING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("a valid id still works, so the handlers did not swallow the happy path")
    void validRequestStillSucceeds() throws Exception {
        Long id = createApplication();

        mockMvc.perform(patch("/api/applications/" + id + "/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SCREENING\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("unauthenticated requests are still 401")
    void unauthenticatedRequestsAreUnauthorized() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized());
    }

    private Long createApplication() throws Exception {
        ResultActions actions = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"role\":\"Engineer\"}"))
                .andExpect(status().isCreated());
        JsonNode json = objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
        return json.get("id").asLong();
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
}
