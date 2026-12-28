package com.codescope.github;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GithubTokenServiceTest {

    @Test
    void renewsAnExpiredToken() {
        var github = mock(GithubClient.class);
        var repository = mock(GithubIntegrationRepository.class);
        var cipher = new TokenCipher("AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=");
        UUID user = UUID.randomUUID();
        String owner = user.toString();
        when(repository.findById(user)).thenReturn(Optional.of(new GithubIntegration(user, "octocat",
                cipher.encrypt("old", owner), cipher.encrypt("refresh", owner),
                Instant.now().minusSeconds(10))));
        when(github.refresh("refresh")).thenReturn(new GithubClient.Tokens("new", "next", null));

        String token = new GithubTokenService(github, cipher, repository).accessToken(user);

        assertEquals("new", token);
        verify(repository).save(any(GithubIntegration.class));
    }
}
