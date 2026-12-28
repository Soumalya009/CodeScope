package com.codescope.github;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codescope.user.User;
import com.codescope.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@SpringBootTest(properties = {"app.github.client-id=test-id",
        "app.github.token-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="})
@AutoConfigureMockMvc
@Transactional
class GithubConnectionTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired GithubIntegrationRepository integrations;
    @Autowired TokenCipher cipher;
    @MockitoBean GithubClient github;

    @Test
    void storesTheTokenEncrypted() throws Exception {
        var user = users.saveAndFlush(new User("gh-test@example.com", "hash", "Test"));
        var me = jwt().jwt(j -> j.subject(user.getId().toString()));
        String body = mvc.perform(get("/api/github/authorize").with(me))
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(body, "$.url");
        String state = UriComponentsBuilder.fromUriString(url).build()
                .getQueryParams().getFirst("state");
        when(github.exchange("code")).thenReturn(new GithubClient.Tokens("plain-token", null, null));
        when(github.login("plain-token")).thenReturn("octocat");

        mvc.perform(get("/api/github/callback").with(me).param("code", "code").param("state", state))
                .andExpect(status().isOk());

        String stored = integrations.findById(user.getId()).orElseThrow().getAccessTokenEnc();
        assertNotEquals("plain-token", stored);
        assertEquals("plain-token", cipher.decrypt(stored, user.getId().toString()));
    }

    @Test
    void rejectsAnUnknownState() throws Exception {
        var me = jwt().jwt(j -> j.subject(java.util.UUID.randomUUID().toString()));

        mvc.perform(get("/api/github/callback").with(me).param("code", "x").param("state", "made-up"))
                .andExpect(status().isBadRequest());
    }
}
