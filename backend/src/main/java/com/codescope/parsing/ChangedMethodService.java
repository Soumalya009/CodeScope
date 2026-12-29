package com.codescope.parsing;

import com.codescope.diff.DiffService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.springframework.stereotype.Service;

@Service
public class ChangedMethodService {

    public record FileMethods(String path, List<MethodChangeDetector.MethodChange> methods,
                              boolean parsed) {
    }

    private final MethodChangeDetector detector;

    public ChangedMethodService(MethodChangeDetector detector) {
        this.detector = detector;
    }

    public List<FileMethods> analyse(Repository repo, String base, String target,
                                     List<DiffService.FileChange> files) throws IOException {
        var result = new ArrayList<FileMethods>();
        for (var file : files) {
            if (!file.path().endsWith(".java")) {
                continue;
            }
            String oldPath = file.oldPath() == null ? file.path() : file.oldPath();
            try {
                String before = file.changeType().equals("ADD") ? null : read(repo, base, oldPath);
                String after = file.changeType().equals("DELETE") ? null
                        : read(repo, target, file.path());
                var methods = detector.detect(before, after);
                if (!methods.isEmpty()) {
                    result.add(new FileMethods(file.path(), methods, true));
                }
            } catch (IllegalArgumentException | StackOverflowError e) {
                result.add(new FileMethods(file.path(), List.of(), false));
            }
        }
        return result;
    }

    private String read(Repository repo, String sha, String path) throws IOException {
        try (var commits = new RevWalk(repo)) {
            var tree = commits.parseCommit(ObjectId.fromString(sha)).getTree();
            try (TreeWalk walk = TreeWalk.forPath(repo, path, tree)) {
                if (walk == null) {
                    throw new IllegalArgumentException("File not found");
                }
                ObjectLoader loader = repo.open(walk.getObjectId(0));
                if (loader.getSize() > 500_000) {
                    throw new IllegalArgumentException("File too large");
                }
                return new String(loader.getBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
