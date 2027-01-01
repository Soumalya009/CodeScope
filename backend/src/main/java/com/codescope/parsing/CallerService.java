package com.codescope.parsing;

import com.codescope.graph.DependencyGraph;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import org.eclipse.jgit.lib.FileMode;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.springframework.stereotype.Service;

@Service
public class CallerService {

    public record Report(List<DependencyGraph.Impact> impacts, int unresolved, int skippedFiles,
                         java.util.Set<String> tests) {
    }

    private final CallExtractor extractor;
    private final DependencyGraph graph;

    public CallerService(CallExtractor extractor, DependencyGraph graph) {
        this.extractor = extractor;
        this.graph = graph;
    }

    public Report report(Repository repo, String base, String target,
                         List<ChangedMethodService.FileMethods> changed) throws IOException {
        var kept = new LinkedHashSet<String>();
        var deleted = new LinkedHashSet<String>();
        for (var file : changed) {
            for (var method : file.methods()) {
                String key = method.type() + "#" + method.signature();
                (method.changeType().equals("DELETED") ? deleted : kept).add(key);
            }
        }

        var after = read(repo, target);
        var extracted = extractor.extract(after.sources());
        int skipped = after.skipped() + extracted.skippedFiles();
        var impacts = new LinkedHashMap<String, DependencyGraph.Impact>();
        for (var impact : graph.dependents(extracted.calls(), kept, 5)) {
            impacts.put(impact.method(), impact);
        }

        // Calls to a deleted method only resolve in the old commit, so look for its callers there.
        if (!deleted.isEmpty()) {
            var before = read(repo, base);
            var old = extractor.extract(before.sources());
            skipped = Math.max(skipped, before.skipped() + old.skippedFiles());
            for (var impact : graph.dependents(old.calls(), deleted, 5)) {
                // Changed and deleted methods are already listed as changes.
                if (!kept.contains(impact.method()) && !deleted.contains(impact.method())) {
                    impacts.merge(impact.method(), impact,
                            (first, second) -> second.distance() < first.distance() ? second : first);
                }
            }
        }

        var sorted = impacts.values().stream()
                .sorted(Comparator.comparingInt(DependencyGraph.Impact::distance))
                .toList();
        return new Report(sorted, extracted.unresolved(), skipped, TestCatalog.find(after.sources()));
    }

    private record Sources(List<String> sources, int skipped) {
    }

    private Sources read(Repository repo, String sha) throws IOException {
        var sources = new ArrayList<String>();
        int skipped = 0;
        try (var commits = new RevWalk(repo); var walk = new TreeWalk(repo)) {
            walk.addTree(commits.parseCommit(ObjectId.fromString(sha)).getTree());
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
        return new Sources(sources, skipped);
    }
}
