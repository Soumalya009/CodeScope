package com.codescope.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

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
class RegistrationTest {

    @Autowired
    MockMvc mvc;

    private ResultActions register(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s","displayName":"Test"}
                """.formatted(email, password);
        return mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void createsAccountWithoutExposingPassword() throws Exception {
        register("Reg-Test@example.com", "long-password-1")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("reg-test@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        register("reg-dup@example.com", "long-password-1").andExpect(status().isCreated());
        register("reg-dup@example.com", "long-password-1").andExpect(status().isConflict());
    }

    @Test
    void rejectsShortPassword() throws Exception {
        register("reg-short@example.com", "abc").andExpect(status().isBadRequest());
    }
}
