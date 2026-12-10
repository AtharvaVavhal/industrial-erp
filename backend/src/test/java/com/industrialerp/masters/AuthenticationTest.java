package com.industrialerp.masters;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Real accounts and real sign-in against the configured database; every fixture is rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthenticationTest {

    private static final String UNIT = "{\"name\":\"ZZT-auth-unit\"}";
    private final String run = "ZZT-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;

    @Test
    void anonymousRequestsAreRefused() throws Exception {
        mvc.perform(get("/api/items")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Sign in to continue."));
        mvc.perform(get("/api/items/export")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/lookups/units").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(UNIT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameAnswer() throws Exception {
        account("ADMIN");
        mvc.perform(formLogin("/api/auth/login").user(run).password("not-the-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Wrong username or password."));
        mvc.perform(formLogin("/api/auth/login").user(run + "-nobody").password("not-the-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Wrong username or password."));
    }

    @Test
    void adminMayWriteButOnlyWithACsrfToken() throws Exception {
        MockHttpSession session = signIn("ADMIN");
        mvc.perform(get("/api/auth/me").session(session)).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(post("/api/lookups/units").session(session).contentType(MediaType.APPLICATION_JSON).content(UNIT))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/lookups/units").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(UNIT)).andExpect(status().isCreated());
    }

    @Test
    void viewerMayReadButNotWrite() throws Exception {
        MockHttpSession session = signIn("VIEWER");
        mvc.perform(get("/api/items").session(session)).andExpect(status().isOk());
        mvc.perform(get("/api/items/export").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/lookups/units").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(UNIT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You do not have permission to do this."));
    }

    @Test
    void signOutEndsTheSession() throws Exception {
        MockHttpSession session = signIn("VIEWER");
        mvc.perform(logout("/api/auth/logout")).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        org.assertj.core.api.Assertions.assertThat(session.isInvalid()).isTrue();
    }

    private void account(String role) {
        jdbc.sql("insert into user_account (username, password_hash, role) values (?, ?, ?)")
                .params(run, encoder.encode("test-password"), role).update();
    }

    private MockHttpSession signIn(String role) throws Exception {
        account(role);
        return (MockHttpSession) mvc.perform(formLogin("/api/auth/login").user(run).password("test-password"))
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession(false);
    }
}
