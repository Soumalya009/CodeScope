package com.codescope.parsing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.jgit.lib.FileMode;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.springframework.stereotype.Service;

@Service
public class CallerService {

    public record MethodCallers(String method, List<String> callers) {
    }

    public record Report(List<MethodCallers> methods, int unresolved, int skippedFiles) {
    }

    private final CallExtractor extractor;

    public CallerService(CallExtractor extractor) {
        this.extractor = extractor;
    }

    public Report report(Repository repo, String target,
                         List<ChangedMethodService.FileMethods> changed) throws IOException {
        var sources = new ArrayList<String>();
        int skipped = 0;
        try (var commits = new RevWalk(repo); var walk = new TreeWalk(repo)) {
            walk.addTree(commits.parseCommit(ObjectId.fromString(target)).getTree());
            walk.setRecursive(true);
            while (walk.next()) {
                boolean isFile = (walk.getFileMode(0).getBits() & FileMode.TYPE_MASK)
                        == FileMode.TYPE_FILE;
                if (!isFile || !walk.getPathString().endsWith(".java")) {
                    continue;
                }
                var loader = repo.open(walk.getObjectId(0));
                if (sources.size() >= 500 || loader.getSize() > 500_000) {
                    skipped++;
                    continue;
                }
                sources.add(new String(loader.getBytes(), StandardCharsets.UTF_8));
            }
        }
        var graph = extractor.extract(sources);
        var result = new ArrayList<MethodCallers>();
        for (var file : changed) {
            for (var method : file.methods()) {
                if (method.changeType().equals("DELETED")) {
                    continue;
                }
                String key = method.type() + "#" + method.signature();
                var callers = graph.calls().stream()
                        .filter(c -> c.callee().equals(key) && !c.caller().equals(key))
                        .map(CallExtractor.Call::caller)
                        .sorted()
                        .toList();
                if (!callers.isEmpty()) {
                    result.add(new MethodCallers(key, callers));
                }
            }
        }
        return new Report(result, graph.unresolved(), skipped + graph.skippedFiles());
    }
}
