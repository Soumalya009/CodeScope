package com.codescope.auth;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwords;

    private User user;

    @BeforeEach
    void createUser() {
        user = users.saveAndFlush(new User("profile-test@example.com",
                passwords.encode("old-password-1"), "Before"));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request
                .with(jwt().jwt(j -> j.subject(user.getId().toString())))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"profile-test@example.com\",\"password\":\"" + password + "\"}"));
    }

    @Test
    void changesTheName() throws Exception {
        send(put("/api/users/me"), "{\"displayName\":\" After \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("After"));
    }

    @Test
    void needsTheCurrentPassword() throws Exception {
        send(put("/api/users/me/password"),
                "{\"currentPassword\":\"wrong\",\"newPassword\":\"new-password-1\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void changingThePasswordEndsSavedLogins() throws Exception {
        var cookie = login("old-password-1").andReturn().getResponse().getCookie("refresh_token");

        send(put("/api/users/me/password"),
                "{\"currentPassword\":\"old-password-1\",\"newPassword\":\"new-password-1\"}")
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().isUnauthorized());
        login("new-password-1").andExpect(status().isOk());
    }
}
