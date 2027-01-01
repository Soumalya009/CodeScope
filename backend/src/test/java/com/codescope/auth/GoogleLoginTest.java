package com.codescope.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GoogleLoginTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @MockitoBean GoogleTokenVerifier google;

    private ResultActions signIn() throws Exception {
        return mvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON)
                .content("{\"credential\":\"token\"}"));
    }

    private void googleSays(String email) {
        when(google.verify("token")).thenReturn(Optional.of(
                new GoogleTokenVerifier.GoogleUser("google-1", email, "Test")));
    }

    @Test
    void createsAnAccountOnFirstSignIn() throws Exception {
        googleSays("google-new@gmail.com");

        signIn().andExpect(status().isOk());

        assertEquals("google-1",
                users.findByEmail("google-new@gmail.com").orElseThrow().getGoogleSubject());
    }

    @Test
    void linkingAnExistingAccountRemovesItsOldPassword() throws Exception {
        users.saveAndFlush(new User("google-old@gmail.com", "old-hash", "Test"));
        googleSays("google-old@gmail.com");

        signIn().andExpect(status().isOk());

        var user = users.findByEmail("google-old@gmail.com").orElseThrow();
        assertEquals("google-1", user.getGoogleSubject());
        assertNotEquals("old-hash", user.getPasswordHash());
    }

    @Test
    void rejectsATokenThatFailsTheCheck() throws Exception {
        when(google.verify("token")).thenReturn(Optional.empty());

        signIn().andExpect(status().isUnauthorized());
    }
}
