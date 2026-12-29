package com.codescope.github;

import com.codescope.diff.GitWorkspace;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.lib.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

/** The only way to open a user's repository: checks ownership, size and commit IDs. */
@Component
public class RepositorySession {

    public interface Task<T> {
        T run(Repository repo, String fullName) throws IOException;
    }

    private final ConnectedRepositoryStore store;
    private final GithubTokenService tokens;
    private final GithubClient github;
    private final GitWorkspace workspace;

    RepositorySession(ConnectedRepositoryStore store, GithubTokenService tokens,
                      GithubClient github, GitWorkspace workspace) {
        this.store = store;
        this.tokens = tokens;
        this.github = github;
        this.workspace = workspace;
    }

    public <T> T open(UUID user, UUID id, String base, String target, Task<T> task) {
        if (!base.matches("[0-9a-f]{40}") || !target.matches("[0-9a-f]{40}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid commit ID.");
        }
        ConnectedRepository saved = store.findByIdAndUserId(id, user).orElse(null);
        if (saved == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        try {
            String token = tokens.accessToken(user);
            if (github.sizeKb(token, saved.getFullName()) > 100_000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Repository is too large.");
            }
            try (Repository repo = workspace.sync(saved.getId(), saved.getFullName(), token)) {
                return task.run(repo, saved.getFullName());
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
