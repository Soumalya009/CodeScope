package com.codescope.github;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ConnectedRepositoryTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ConnectedRepositoryStore store;
    @MockitoBean GithubClient github;
    @MockitoBean GithubTokenService tokens;

    @Test
    void addsOnlyAccessibleRepositories() throws Exception {
        var user = users.saveAndFlush(new User("repo-test@example.com", "hash", "Test"));
        var me = jwt().jwt(j -> j.subject(user.getId().toString()));
        when(tokens.accessToken(user.getId())).thenReturn("t");
        when(github.repositories("t")).thenReturn(
                List.of(new GithubClient.Repo(1, "octo/demo", true, "main", "Java")));

        mvc.perform(post("/api/repositories").with(me)
                .contentType(MediaType.APPLICATION_JSON).content("{\"githubId\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/repositories").with(me)
                .contentType(MediaType.APPLICATION_JSON).content("{\"githubId\":2}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void hidesAnotherUsersRepository() throws Exception {
        var owner = users.saveAndFlush(new User("owner-test@example.com", "hash", "Owner"));
        var repo = store.saveAndFlush(
                new ConnectedRepository(owner.getId(), 5, "octo/private", "main"));
        var other = jwt().jwt(j -> j.subject(UUID.randomUUID().toString()));

        mvc.perform(get("/api/repositories/" + repo.getId() + "/branches").with(other))
                .andExpect(status().isNotFound());
    }
}
