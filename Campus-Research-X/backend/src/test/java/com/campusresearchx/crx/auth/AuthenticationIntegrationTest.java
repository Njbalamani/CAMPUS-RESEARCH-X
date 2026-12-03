package com.campusresearchx.crx.auth;

import com.campusresearchx.crx.common.DomainEnums.AppRole;
import com.campusresearchx.crx.support.AbstractIntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationIntegrationTest extends AbstractIntegrationTest {

    private static final String EMAIL = "admin.auth@campusresearchx.edu";
    private static final String PASSWORD = "Admin@123";

    @BeforeEach
    void setUp() {
        seedUser(EMAIL, PASSWORD, AppRole.SUPER_ADMIN);
    }

    @Test
    void loginWithSeededAdminReturnsAccessAndRefreshTokens() throws Exception {
        MvcResult result = login(EMAIL, PASSWORD);
        JsonNode body = jsonTree(result);

        assertThat(body.get("accessToken").asText()).isNotBlank();
        assertThat(body.get("refreshToken").asText()).isNotBlank();
        assertThat(body.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(body.get("expiresIn").asLong()).isPositive();
        assertThat(body.get("user").get("email").asText()).isEqualTo(EMAIL);
        assertThat(body.get("user").get("roles").toString()).contains("SUPER_ADMIN");
    }

    @Test
    void accessTokenGrantsAccessToMeEndpoint() throws Exception {
        String token = loginToken(EMAIL, PASSWORD);

        mockMvc.perform(jsonGet("/api/auth/me", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.roles[0]").value("SUPER_ADMIN"));
    }

    @Test
    void meEndpointWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(jsonGet("/api/auth/me", null))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidCredentialsAreRejected() throws Exception {
        mockMvc.perform(jsonPost("/api/auth/login", null, map("email", EMAIL, "password", "WrongPassword1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenRotatesAndIssuesNewAccessToken() throws Exception {
        JsonNode loginBody = jsonTree(login(EMAIL, PASSWORD));
        String oldRefresh = loginBody.get("refreshToken").asText();

        MvcResult refreshResult = mockMvc.perform(jsonPost("/api/auth/refresh", null,
                        map("refreshToken", oldRefresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(EMAIL))
                .andReturn();

        JsonNode refreshBody = jsonTree(refreshResult);
        assertThat(refreshBody.get("refreshToken").asText()).isNotEqualTo(oldRefresh);

        mockMvc.perform(jsonGet("/api/auth/me", refreshBody.get("accessToken").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void invalidRefreshTokenIsUnauthorized() throws Exception {
        mockMvc.perform(jsonPost("/api/auth/refresh", null, map("refreshToken", "not-a-real-token")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void incomingRequestIdIsEchoedInResponseHeader() throws Exception {
        String token = loginToken(EMAIL, PASSWORD);

        mockMvc.perform(jsonGet("/api/auth/me", token).header("X-Request-Id", "trace-abc_123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "trace-abc_123"));
    }

    @Test
    void unsafeRequestIdIsReplacedWithGeneratedValue() throws Exception {
        mockMvc.perform(jsonGet("/api/auth/me", null).header("X-Request-Id", "bad id!"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(header().string("X-Request-Id", org.hamcrest.Matchers.not("bad id!")));
    }
}
