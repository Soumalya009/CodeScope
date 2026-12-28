package com.codescope.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginTest {

    @Autowired
    MockMvc mvc;

    @BeforeEach
    void createUser() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"login-test@example.com","password":"long-password-1","displayName":"Test"}
                        """)).andExpect(status().isCreated());
    }

    private ResultActions login(String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"login-test@example.com","password":"%s"}
                        """.formatted(password)));
    }

    @Test
    void validLoginGivesWorkingToken() throws Exception {
        String body = login("long-password-1").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.accessToken");

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("login-test@example.com"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        login("wrong-password").andExpect(status().isUnauthorized());
    }

    @Test
    void fakeTokenIsRejected() throws Exception {
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer fake.token.value"))
                .andExpect(status().isUnauthorized());
    }

    private jakarta.servlet.http.Cookie refreshCookie() throws Exception {
        return login("long-password-1").andReturn().getResponse().getCookie("refresh_token");
    }

    @Test
    void oldRefreshTokenCannotBeReused() throws Exception {
        var first = refreshCookie();
        var second = mvc.perform(post("/api/auth/refresh").cookie(first))
                .andExpect(status().isOk())
                .andReturn().getResponse().getCookie("refresh_token");

        mvc.perform(post("/api/auth/refresh").cookie(first)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/refresh").cookie(second)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        var cookie = refreshCookie();

        mvc.perform(post("/api/auth/logout").cookie(cookie)).andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedFailuresAreBlocked() throws Exception {
        String body = """
                {"email":"limit-test@example.com","password":"wrong-password"}
                """;
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests());
    }
}
