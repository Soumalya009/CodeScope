package com.codescope.github;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CompareControllerTest {

    @Autowired MockMvc mvc;

    private final String sha = "a".repeat(40);

    private void expect(String base, int code) throws Exception {
        mvc.perform(get("/api/repositories/" + UUID.randomUUID() + "/overview")
                .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString())))
                .param("base", base).param("target", sha))
                .andExpect(status().is(code));
    }

    @Test
    void rejectsInvalidCommitIds() throws Exception {
        expect("main", 400);
    }

    @Test
    void hidesRepositoriesYouDoNotOwn() throws Exception {
        expect(sha, 404);
    }
}
