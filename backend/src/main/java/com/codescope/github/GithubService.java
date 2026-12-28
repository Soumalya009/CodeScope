package com.codescope.github;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
class GithubService {

    private record Pending(UUID userId, Instant expires) {
    }

    private final Map<String, Pending> states = new ConcurrentHashMap<>();
    private final GithubClient github;
    private final TokenCipher cipher;
    private final GithubIntegrationRepository integrations;
    private final String clientId;
    private final String redirectUri;

    GithubService(GithubClient github, TokenCipher cipher, GithubIntegrationRepository integrations,
                  @Value("${app.github.client-id}") String clientId,
                  @Value("${app.github.redirect-uri}") String redirectUri) {
        this.github = github;
        this.cipher = cipher;
        this.integrations = integrations;
        this.clientId = clientId;
        this.redirectUri = redirectUri;
    }

    String authorizeUrl(UUID userId) {
        if (clientId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "GitHub is not set up.");
        }
        states.values().removeIf(p -> p.expires().isBefore(Instant.now()));
        String state = UUID.randomUUID().toString();
        states.put(state, new Pending(userId, Instant.now().plusSeconds(600)));
        return UriComponentsBuilder.fromUriString("https://github.com/login/oauth/authorize")
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state)
                .encode().toUriString();
    }

    String connect(UUID userId, String code, String state) {
        Pending pending = states.remove(state);
        if (pending == null || !pending.userId().equals(userId)
                || pending.expires().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please try connecting again.");
        }
        var tokens = github.exchange(code);
        String login = github.login(tokens.access());
        String owner = userId.toString();
        String refresh = tokens.refresh() == null ? null : cipher.encrypt(tokens.refresh(), owner);
        integrations.save(new GithubIntegration(userId, login,
                cipher.encrypt(tokens.access(), owner), refresh, tokens.expiresAt()));
        return login;
    }

    Optional<String> connectedLogin(UUID userId) {
        return integrations.findById(userId).map(GithubIntegration::getGithubLogin);
    }

    void disconnect(UUID userId) {
        integrations.deleteById(userId);
    }
}
