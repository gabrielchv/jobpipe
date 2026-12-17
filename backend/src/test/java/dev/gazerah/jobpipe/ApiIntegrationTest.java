package dev.gazerah.jobpipe;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String email;
    private String password = "password123";

    @BeforeEach
    void setUp() {
        email = "user-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/applications"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signupLoginAndRefreshRoundTrip() throws Exception {
        JsonNode signup = signupResponse();
        String access = signup.get("token").asText();
        String refresh = signup.get("refreshToken").asText();

        login();

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/api/applications").header("Authorization", bearer(access)))
                .andExpect(status().isOk());
    }

    @Test
    void createsAndListsApplications() throws Exception {
        String token = signup();

        createApplication(token, "Acme", "Backend Engineer")
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/applications").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].company").value("Acme"));
    }

    @Test
    void rejectsIllegalStatusTransition() throws Exception {
        String token = signup();
        Long id = createApplicationId(token, "Acme", "Backend Engineer");

        mockMvc.perform(patch("/api/applications/" + id + "/status")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OFFER\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void acceptsLegalStatusTransition() throws Exception {
        String token = signup();
        Long id = createApplicationId(token, "Acme", "Backend Engineer");

        mockMvc.perform(patch("/api/applications/" + id + "/status")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SCREENING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SCREENING"));
    }

    @Test
    void signupRejectsDuplicateEmail() throws Exception {
        signup();

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupBody()))
                .andExpect(status().isConflict());
    }

    private String signup() throws Exception {
        return readField(signupRequest().andExpect(status().isCreated()), "token");
    }

    private JsonNode signupResponse() throws Exception {
        return objectMapper.readTree(signupRequest()
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private ResultActions signupRequest() throws Exception {
        return mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signupBody()));
    }

    private void login() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk());
    }

    private String signupBody() {
        return "{\"fullName\":\"Gabriel\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private ResultActions createApplication(String token, String company, String role) throws Exception {
        return mockMvc.perform(post("/api/applications")
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationBody(company, role)));
    }

    private Long createApplicationId(String token, String company, String role) throws Exception {
        ResultActions actions = createApplication(token, company, role).andExpect(status().isCreated());
        JsonNode json = objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private String applicationBody(String company, String role) {
        return "{\"company\":\"%s\",\"role\":\"%s\"}".formatted(company, role);
    }

    private String readField(ResultActions actions, String field) throws Exception {
        JsonNode json = objectMapper.readTree(actions.andReturn().getResponse().getContentAsString());
        return json.get(field).asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void signupRejectsAnOverlongNameWith400NotA500() throws Exception {
        // `full_name` is VARCHAR(255). Without a @Size bound a 300-character
        // name passed validation and failed at the insert, which the generic
        // handler turned into a 500 — a client error reported as a server fault.
        String longName = "a".repeat(300);
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"" + longName + "\",\"email\":\"" + email
                                + "\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signupRejectsAMalformedEmailWith400() throws Exception {
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Gabriel\",\"email\":\"not-an-email\",\"password\":\"password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void creatingAnApplicationRejectsANonHttpUrl() throws Exception {
        // The url is rendered straight into an <a href>; a `javascript:` value
        // would execute when the owner clicked "Open job posting".
        String token = signup();

        for (String url : new String[]{"javascript:alert(1)", "data:text/html,<script>alert(1)</script>", "ftp://x"}) {
            mockMvc.perform(post("/api/applications")
                            .header("Authorization", bearer(token))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"company\":\"Acme\",\"role\":\"Engineer\",\"url\":\"" + url + "\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void creatingAnApplicationAcceptsAnHttpsUrl() throws Exception {
        String token = signup();

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"role\":\"Engineer\",\"url\":\"https://example.com/jobs/1\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void logoutRevokesAccessAndRefreshTokens() throws Exception {
        JsonNode signup = signupResponse();
        String access = signup.get("token").asText();
        String refresh = signup.get("refreshToken").asText();

        mockMvc.perform(get("/api/applications").header("Authorization", bearer(access)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/logout").header("Authorization", bearer(access)))
                .andExpect(status().isNoContent());

        // The access token named the old token version; the filter refuses it.
        mockMvc.perform(get("/api/applications").header("Authorization", bearer(access)))
                .andExpect(status().isUnauthorized());

        // And the refresh token cannot mint a new pair.
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loggingInAgainAfterLogoutWorks() throws Exception {
        JsonNode signup = signupResponse();
        String access = signup.get("token").asText();

        mockMvc.perform(post("/api/auth/logout").header("Authorization", bearer(access)))
                .andExpect(status().isNoContent());

        // A fresh login names the new token version and is accepted.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void logoutRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creatingAnApplicationRejectsOversizedNotes() throws Exception {
        String token = signup();
        String notes = "n".repeat(4001);

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"company\":\"Acme\",\"role\":\"Engineer\",\"notes\":\"" + notes + "\"}"))
                .andExpect(status().isBadRequest());
    }
}
