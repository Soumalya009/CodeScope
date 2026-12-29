package com.codescope.github;

import com.codescope.diff.GitWorkspace;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/repositories")
class ConnectedRepositoryController {

    record AddRequest(long githubId) {
    }

    record View(UUID id, String fullName, String defaultBranch) {
        static View of(ConnectedRepository r) {
            return new View(r.getId(), r.getFullName(), r.getDefaultBranch());
        }
    }

    private final ConnectedRepositoryStore store;
    private final GithubTokenService tokens;
    private final GithubClient github;
    private final GitWorkspace workspace;

    ConnectedRepositoryController(ConnectedRepositoryStore store, GithubTokenService tokens,
                                  GithubClient github, GitWorkspace workspace) {
        this.workspace = workspace;
        this.store = store;
        this.tokens = tokens;
        this.github = github;
    }

    @GetMapping
    List<View> list(@AuthenticationPrincipal Jwt jwt) {
        return store.findByUserIdOrderByFullName(userId(jwt)).stream().map(View::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    View add(@AuthenticationPrincipal Jwt jwt, @RequestBody AddRequest request) {
        UUID user = userId(jwt);
        // Only repositories that GitHub says this user can access may be added.
        var repo = call(jwt, github::repositories).stream()
                .filter(r -> r.id() == request.githubId())
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return View.of(store.findByUserIdAndGithubId(user, repo.id())
                .orElseGet(() -> store.save(new ConnectedRepository(
                        user, repo.id(), repo.fullName(), repo.defaultBranch()))));
    }

    @GetMapping("/{id}")
    View one(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return View.of(owned(jwt, id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        store.delete(owned(jwt, id));
        workspace.delete(id);
    }

    @GetMapping("/{id}/branches")
    List<GithubClient.Branch> branches(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        var repo = owned(jwt, id);
        return call(jwt, token -> github.branches(token, repo.getFullName()));
    }

    @GetMapping("/{id}/commits")
    List<GithubClient.Commit> commits(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                      @RequestParam String branch,
                                      @RequestParam(defaultValue = "1") int page) {
        var repo = owned(jwt, id);
        return call(jwt, token -> github.commits(token, repo.getFullName(), branch, Math.max(page, 1)));
    }

    private ConnectedRepository owned(Jwt jwt, UUID id) {
        return store.findByIdAndUserId(id, userId(jwt))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private <T> T call(Jwt jwt, Function<String, T> request) {
        try {
            return request.apply(tokens.accessToken(userId(jwt)));
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "GitHub request failed.", e);
        }
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}

