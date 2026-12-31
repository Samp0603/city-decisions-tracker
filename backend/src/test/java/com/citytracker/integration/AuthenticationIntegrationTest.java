package com.citytracker.integration;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    @Value("${app.security.reviewer.username}")
    String username;

    @Value("${app.security.reviewer.password}")
    String password;

    @Test
    void csrfEndpointReturnsSessionBoundTokenAndHeaderName() throws Exception {
        MvcResult result = mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        assertNotNull(result.getRequest().getSession(false));
    }

    @Test
    void sessionEndpointReportsAnonymousSessionUsingContractShape() throws Exception {
        mvc.perform(get("/api/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.username").value(nullValue()))
                .andExpect(jsonPath("$.roles").isArray())
                .andExpect(jsonPath("$.roles.length()").value(0));
    }

    @Test
    void loginRequiresCsrfAndRejectsInvalidCredentials() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(username, password)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));

        CsrfContext csrf = csrfContext();
        mvc.perform(loginRequest(username, "incorrect-test-password", csrf))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void reviewerLoginCreatesSessionAndSessionEndpointReturnsReviewerRole() throws Exception {
        CsrfContext csrf = csrfContext();
        MvcResult login = mvc.perform(loginRequest(username, password, csrf))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_REVIEWER"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);

        mvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_REVIEWER"));

        mvc.perform(get("/api/documents/999999/pages"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(get("/api/documents/999999/pages").session(session))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "non-reviewer", roles = "USER")
    void authenticatedNonReviewerGetsForbiddenForPrivateDocumentRoute() throws Exception {
        mvc.perform(get("/api/documents/999999/pages"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void logoutRequiresCsrfInvalidatesSessionAndClearsAuthentication() throws Exception {
        CsrfContext initialCsrf = csrfContext();
        MvcResult login = mvc.perform(loginRequest(username, password, initialCsrf))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);

        mvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isForbidden());

        CsrfContext refreshedCsrf = csrfContext(session);
        mvc.perform(post("/api/auth/logout").session(session)
                        .header(refreshedCsrf.headerName(), refreshedCsrf.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.message").value("Logged out successfully."));

        mvc.perform(get("/api/auth/session"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void stalePreLoginTokenIsRejectedBeforeLogoutAndFreshTokenRecovers() throws Exception {
        CsrfContext initial = csrfContext();
        MvcResult login = mvc.perform(loginRequest(username, password, initial))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);

        mvc.perform(post("/api/auth/logout").session(session)
                        .header(initial.headerName(), initial.token()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        mvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true));

        CsrfContext fresh = csrfContext(session);
        mvc.perform(post("/api/auth/logout").session(session)
                        .header(fresh.headerName(), fresh.token()))
                .andExpect(status().isOk());
    }

    @Test
    void undefinedApiAndMissingStaticResourceReturn404InsteadOf500() throws Exception {
        for (String path : List.of("/api/not-an-endpoint", "/missing-demo-page.html")) {
            mvc.perform(get(path))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    private CsrfContext csrfContext() throws Exception {
        return csrfContext(null);
    }

    private CsrfContext csrfContext(MockHttpSession session) throws Exception {
        MockHttpServletRequestBuilder request = get("/api/auth/csrf");
        if (session != null) request.session(session);
        MvcResult result = mvc.perform(request).andExpect(status().isOk()).andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        MockHttpSession resultingSession = (MockHttpSession) result.getRequest().getSession(false);
        return new CsrfContext(body.path("headerName").asText(), body.path("token").asText(),
                session == null ? resultingSession : session);
    }

    private MockHttpServletRequestBuilder loginRequest(String username, String password,
            CsrfContext csrf) throws Exception {
        return post("/api/auth/login")
                .session(csrf.session())
                .header(csrf.headerName(), csrf.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(username, password));
    }

    private String loginJson(String username, String password) throws Exception {
        return objectMapper.writeValueAsString(java.util.Map.of(
                "username", username, "password", password));
    }

    private record CsrfContext(String headerName, String token, MockHttpSession session) { }
}
