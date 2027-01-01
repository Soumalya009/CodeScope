package com.codescope.auth;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PasswordResetTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder passwords;

    private void expect(String path, String json, int code) throws Exception {
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().is(code));
    }

    @Test
    void aLinkWorksOnlyOnce() throws Exception {
        var user = users.saveAndFlush(new User("reset-test@example.com", "old", "Test"));
        String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest("test-token".getBytes(StandardCharsets.UTF_8)));
        jdbc.sql("INSERT INTO password_reset_tokens (token_hash, user_id, expires_at) "
                        + "VALUES (:hash, :user, now() + interval '30 minutes')")
                .param("hash", hash).param("user", user.getId()).update();
        String body = "{\"token\":\"test-token\",\"newPassword\":\"new-password-1\"}";

        expect("/api/auth/reset-password", body, 204);
        expect("/api/auth/reset-password", body, 400);

        assertTrue(passwords.matches("new-password-1",
                users.findById(user.getId()).orElseThrow().getPasswordHash()));
    }

    @Test
    void unknownEmailGetsTheSameAnswer() throws Exception {
        expect("/api/auth/forgot-password", "{\"email\":\"nobody@example.com\"}", 202);
    }
}
