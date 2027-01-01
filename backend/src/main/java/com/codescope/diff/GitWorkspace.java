package com.codescope.diff;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.eclipse.jgit.util.FileUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class GitWorkspace {

    private final Path root;
    // One lock per repository, so a slow download only delays requests for that repository.
    private final Map<UUID, Object> locks = new ConcurrentHashMap<>();

    public GitWorkspace(@Value("${app.workspace:../workspace}") String directory) {
        this.root = Path.of(directory).toAbsolutePath().normalize();
    }

    public void delete(UUID id) {
        synchronized (lock(id)) {
            remove(id);
        }
    }

    private void remove(UUID id) {
        try {
            FileUtils.delete(root.resolve(id + ".git").toFile(),
                    FileUtils.RECURSIVE | FileUtils.SKIP_MISSING | FileUtils.RETRY);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
    // The folder name is our own UUID, so user input never becomes a file path.
    public Repository sync(UUID id, String fullName, String token)
            throws IOException, GitAPIException {
        synchronized (lock(id)) {
            return download(id, fullName, token);
        }
    }

    private Object lock(UUID id) {
        return locks.computeIfAbsent(id, key -> new Object());
    }

    private Repository download(UUID id, String fullName, String token)
            throws IOException, GitAPIException {
        File dir = root.resolve(id + ".git").toFile();
        var credentials = new UsernamePasswordCredentialsProvider("x-access-token", token);
        if (new File(dir, "HEAD").exists()) {
            try (Git git = Git.open(dir)) {
                git.fetch().setRefSpecs("+refs/heads/*:refs/heads/*").setRemoveDeletedRefs(true)
                        .setCredentialsProvider(credentials).setTimeout(30).call();
            }
        } else {
            try {
                Git.cloneRepository().setURI("https://github.com/" + fullName + ".git")
                        .setDirectory(dir).setBare(true)
                        .setCredentialsProvider(credentials).setTimeout(30).call().close();
            } catch (GitAPIException e) {
                FileUtils.delete(dir, FileUtils.RECURSIVE | FileUtils.SKIP_MISSING);
                throw e;
            }
        }
        return new FileRepositoryBuilder().setGitDir(dir).setMustExist(true).build();
    }
}

