package com.codescope.parsing;

import com.codescope.graph.DependencyGraph;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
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
        var extracted = extractor.extract(sources);
        var keys = new LinkedHashSet<String>();
        for (var file : changed) {
            for (var method : file.methods()) {
                if (!method.changeType().equals("DELETED")) {
                    keys.add(method.type() + "#" + method.signature());
                }
            }
        }
        return new Report(graph.dependents(extracted.calls(), keys, 5),
                extracted.unresolved(), skipped + extracted.skippedFiles(), TestCatalog.find(sources));
    }
}

