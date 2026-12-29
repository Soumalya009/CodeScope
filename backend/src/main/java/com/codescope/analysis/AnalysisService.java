package com.codescope.analysis;

import com.codescope.diff.DiffService;
import com.codescope.github.RepositorySession;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class AnalysisService {

    private final RepositorySession session;
    private final DiffService diffs;
    private final ChangedMethodService methods;
    private final CallerService callers;
    private final ImpactAnalysisRepository analyses;

    public AnalysisService(RepositorySession session, DiffService diffs,
                           ChangedMethodService methods, CallerService callers,
                           ImpactAnalysisRepository analyses) {
        this.session = session;
        this.diffs = diffs;
        this.methods = methods;
        this.callers = callers;
        this.analyses = analyses;
    }

    public ImpactAnalysis run(UUID user, UUID repositoryId, String base, String target) {
        return session.open(user, repositoryId, base, target, (repo, name) -> {
            var changed = methods.analyse(repo, base, target, diffs.compare(repo, base, target));
            var report = callers.report(repo, target, changed);
            var descriptions = changed.stream()
                    .flatMap(file -> file.methods().stream())
                    .map(m -> ImpactRanker.limit(
                            m.changeType() + " " + m.type() + "#" + m.signature(), 2000))
                    .toList();
            return analyses.save(new ImpactAnalysis(user, repositoryId, name, base, target,
                    descriptions, ImpactRanker.rank(report.impacts()),
                    report.unresolved(), report.skippedFiles()));
        });
    }
}
