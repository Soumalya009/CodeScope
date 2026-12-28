package com.codescope.github;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/github")
class GithubController {

    private final GithubService github;

    GithubController(GithubService github) {
        this.github = github;
    }

    @GetMapping("/authorize")
    Map<String, String> authorize(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("url", github.authorizeUrl(id(jwt)));
    }

    @GetMapping("/callback")
    Map<String, String> callback(@AuthenticationPrincipal Jwt jwt,
                                 @RequestParam String code, @RequestParam String state) {
        return Map.of("login", github.connect(id(jwt), code, state));
    }

    @GetMapping("/status")
    Map<String, String> status(@AuthenticationPrincipal Jwt jwt) {
        return Map.of("login", github.connectedLogin(id(jwt)).orElse(""));
    }

    @DeleteMapping("/disconnect")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void disconnect(@AuthenticationPrincipal Jwt jwt) {
        github.disconnect(id(jwt));
    }

    private static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
