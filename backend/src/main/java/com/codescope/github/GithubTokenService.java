package com.codescope.github;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class GithubTokenService {

    private final GithubClient github;
    private final TokenCipher cipher;
    private final GithubIntegrationRepository integrations;

    GithubTokenService(GithubClient github, TokenCipher cipher,
                       GithubIntegrationRepository integrations) {
        this.github = github;
        this.cipher = cipher;
        this.integrations = integrations;
    }

    // synchronized: GitHub refresh tokens work only once.
    synchronized String accessToken(UUID userId) {
        var saved = integrations.findById(userId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.CONFLICT, "Connect GitHub first."));
        String owner = userId.toString();
        if (saved.getExpiresAt() == null
                || saved.getExpiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return cipher.decrypt(saved.getAccessTokenEnc(), owner);
        }
        if (saved.getRefreshTokenEnc() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Please reconnect GitHub.");
        }
        var tokens = github.refresh(cipher.decrypt(saved.getRefreshTokenEnc(), owner));
        String refresh = tokens.refresh() == null ? null : cipher.encrypt(tokens.refresh(), owner);
        integrations.save(new GithubIntegration(userId, saved.getGithubLogin(),
                cipher.encrypt(tokens.access(), owner), refresh, tokens.expiresAt()));
        return tokens.access();
    }
}
