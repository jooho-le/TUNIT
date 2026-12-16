package com.tunit.foundation;

import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles(value={"test", "assessment-http"}, inheritProfiles=false)
@TestPropertySource(properties={"ASSESSMENT_HTTP_ENABLED=true", "APP_PUBLIC_URL=http://s.jedutools.io:23107", "SESSION_COOKIE_SECURE=false", "DB_URL=jdbc:postgresql://127.0.0.1:5432/tunit_assessment", "DB_USERNAME=tunit_assessment", "DB_PASSWORD=policy-test-only", "TUNIT_LOG_DIRECTORY=build/assessment-test-logs", "app.logging.directory=build/assessment-test-logs"})
class AssessmentHttpSecurityTest extends FoundationIntegrationTest {
    // application-test.yml still points the actual datasource at the script-owned temporary cluster.
    @DynamicPropertySource static void expiry(DynamicPropertyRegistry registry) {
        registry.add("ASSESSMENT_HTTP_EXPIRES_AT", () -> Instant.now().plusSeconds(86400).toString());
        registry.add("app.logging.directory", () -> "build/assessment-test-logs");
    }
    @Test void signupUsesBCryptAndLoginRetainsCsrfAuthorizationAndLogoutCookiePolicy() throws Exception {
        var token = mvc.perform(get("/api/v1/auth/csrf").header("Host", "s.jedutools.io:23107")).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession) token.getRequest().getSession(false);
        var csrf = mapper.readTree(token.getResponse().getContentAsString());
        String email = UUID.randomUUID()+"@example.test", password = "Assessment-test-password";
        String body = mapper.writeValueAsString(Map.of("email", email, "password", password, "nickname", "합성 채점 계정"));
        mvc.perform(post("/api/v1/auth/signup").header("Host", "s.jedutools.io:23107").contentType("application/json").content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/auth/signup").session(session).header("Host", "s.jedutools.io:23107").header(csrf.get("headerName").asText(), csrf.get("token").asText()).contentType("application/json").content(body)).andExpect(status().isCreated());
        var hash = jdbc.queryForObject("select password_hash from users where email=?", String.class, email);
        assertThat(hash).startsWith("$2"); assertThat(encoder.matches(password, hash)).isTrue();
        mvc.perform(post("/api/v1/auth/login").session(session).header("Host", "s.jedutools.io:23107").header(csrf.get("headerName").asText(), csrf.get("token").asText()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email,"password",password)))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").session(session).header("Host", "s.jedutools.io:23107")).andExpect(status().isOk());
        var rotated = mvc.perform(get("/api/v1/auth/csrf").session(session).header("Host", "s.jedutools.io:23107")).andReturn();
        var next = mapper.readTree(rotated.getResponse().getContentAsString());
        mvc.perform(post("/api/v1/auth/logout").session(session).header("Host", "s.jedutools.io:23107").header(next.get("headerName").asText(), next.get("token").asText()))
            .andExpect(status().isNoContent()).andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("TUNIT_ASSESSMENT_SESSION=")));
        assertThat(session.isInvalid()).isTrue();
    }
    @Test void sameHostOtherPortsAndForeignOriginsAreRejectedEvenBeforeCsrf() throws Exception {
        mvc.perform(get("/api/v1/auth/csrf").header("Host", "s.jedutools.io:23108")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auth/csrf").header("Host", "s.jedutools.io:23107").header("Origin", "http://s.jedutools.io:23108")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/auth/me").header("Host", "s.jedutools.io:23107")).andExpect(status().isUnauthorized());
    }
    @Test void realEmailSignupIsRejectedWithoutCreatingAUser() throws Exception {
        var token = mvc.perform(get("/api/v1/auth/csrf").header("Host", "s.jedutools.io:23107")).andReturn();
        var csrf = mapper.readTree(token.getResponse().getContentAsString());
        String email = UUID.randomUUID()+"@example.com";
        mvc.perform(post("/api/v1/auth/signup").session((MockHttpSession) token.getRequest().getSession(false)).header("Host", "s.jedutools.io:23107")
            .header(csrf.get("headerName").asText(), csrf.get("token").asText()).contentType("application/json")
            .content(mapper.writeValueAsString(Map.of("email",email,"password","Assessment-test-password","nickname","가상"))))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("ASSESSMENT_EMAIL_REQUIRED"));
        assertThat(users.existsByEmailIgnoreCase(email)).isFalse();
    }
}
