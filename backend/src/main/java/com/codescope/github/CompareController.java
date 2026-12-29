package com.codescope.github;

import com.codescope.diff.DiffService;
import com.codescope.diff.GitWorkspace;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.lib.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
class CompareController {

    private interface Task<T> {
        T run(Repository repo) throws IOException;
    }

    private final ConnectedRepositoryStore store;
    private final GithubTokenService tokens;
    private final GithubClient github;
    private final GitWorkspace workspace;
    private final DiffService diffs;
    private final ChangedMethodService methods;
    private final CallerService callers;

    CompareController(ConnectedRepositoryStore store, GithubTokenService tokens,
                      GithubClient github, GitWorkspace workspace, DiffService diffs,
                      ChangedMethodService methods, CallerService callers) {
        this.store = store;
        this.tokens = tokens;
        this.github = github;
        this.workspace = workspace;
        this.diffs = diffs;
        this.methods = methods;
        this.callers = callers;
    }

    @GetMapping("/api/repositories/{id}/compare")
    List<DiffService.FileChange> compare(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        return withRepository(jwt, id, base, target, repo -> diffs.compare(repo, base, target));
    }

    @GetMapping("/api/repositories/{id}/changed-methods")
    List<ChangedMethodService.FileMethods> changedMethods(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id, @RequestParam String base, @RequestParam String target) {
        return withRepository(jwt, id, base, target, repo -> {
            var files = diffs.compare(repo, base, target);
            return methods.analyse(repo, base, target, files);
        });
    }

    @GetMapping("/api/repositories/{id}/callers")
    CallerService.Report callers(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestParam String base, @RequestParam String target) {
        return withRepository(jwt, id, base, target, repo -> {
            var files = diffs.compare(repo, base, target);
            var changed = methods.analyse(repo, base, target, files);
            return callers.report(repo, target, changed);
        });
    }

    private <T> T withRepository(Jwt jwt, UUID id, String base, String target, Task<T> task) {
        if (!base.matches("[0-9a-f]{40}") || !target.matches("[0-9a-f]{40}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid commit ID.");
        }
        UUID user = UUID.fromString(jwt.getSubject());
        ConnectedRepository saved = store.findByIdAndUserId(id, user).orElse(null);
        if (saved == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        try {
            String token = tokens.accessToken(user);
            if (github.sizeKb(token, saved.getFullName()) > 100_000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Repository is too large.");
            }
            try (Repository repo = workspace.sync(saved.getId(), saved.getFullName(),token)) {
                return task.run(repo);
            }
        } catch (MissingObjectException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Commit not found.", e);
        } catch (GitAPIException | RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not fetch from GitHub.", e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
