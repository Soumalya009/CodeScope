package com.codescope.github;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
class GithubRepositoryController {

    private final GithubTokenService tokens;
    private final GithubClient github;

    GithubRepositoryController(GithubTokenService tokens, GithubClient github) {
        this.tokens = tokens;
        this.github = github;
    }

    @GetMapping("/api/github/repositories")
    List<GithubClient.Repo> list(@AuthenticationPrincipal Jwt jwt) {
        try {
            return github.repositories(tokens.accessToken(UUID.fromString(jwt.getSubject())));
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "GitHub request failed. Try reconnecting.", e);
        }
    }
}
