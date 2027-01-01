package com.codescope.analysis;

import com.codescope.diff.DiffService;
import com.codescope.github.RepositorySession;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import com.codescope.risk.RiskEngine;
import com.codescope.risk.RiskPrediction;
import com.codescope.risk.RiskPredictionRepository;
import com.codescope.testrec.SemanticRecommender;
import com.codescope.testrec.TestRecommendation;
import com.codescope.testrec.TestRecommendationRepository;
import com.codescope.testrec.TestRecommender;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AnalysisService {

    private final RepositorySession session;
    private final DiffService diffs;
    private final ChangedMethodService methods;
    private final CallerService callers;
    private final ImpactAnalysisRepository analyses;
    private final RiskEngine riskEngine;
    private final RiskPredictionRepository risks;
    private final TransactionTemplate transaction;
    private final TestRecommender recommender;
    private final SemanticRecommender semantic;
    private final TestRecommendationRepository recommendations;

    public AnalysisService(RepositorySession session, DiffService diffs,
                           ChangedMethodService methods, CallerService callers,
                           ImpactAnalysisRepository analyses, RiskEngine riskEngine,
                           RiskPredictionRepository risks, TransactionTemplate transaction,
                           TestRecommender recommender, SemanticRecommender semantic,
                           TestRecommendationRepository recommendations) {
        this.session = session;
        this.diffs = diffs;
        this.methods = methods;
        this.callers = callers;
        this.analyses = analyses;
        this.riskEngine = riskEngine;
        this.risks = risks;
        this.transaction = transaction;
        this.recommender = recommender;
        this.semantic = semantic;
        this.recommendations = recommendations;
    }

    public ImpactAnalysis run(UUID user, UUID repositoryId, String base, String target) {
        return session.open(user, repositoryId, base, target, (repo, name) -> {
            var files = diffs.compare(repo, base, target);
            var changed = methods.analyse(repo, base, target, files);
            var report = callers.report(repo, base, target, changed);
            var descriptions = changed.stream()
                    .flatMap(file -> file.methods().stream())
                    .map(m -> ImpactRanker.limit(
                            m.changeType() + " " + m.type() + "#" + m.signature(), 2000))
                    .toList();
            var risk = riskEngine.assess(files, changed, report.impacts().stream()
                    .map(i -> new RiskEngine.Reach(i.method(), i.distance())).toList());
            var changedKeys = changed.stream()
                    .flatMap(file -> file.methods().stream())
                    .map(m -> m.type() + "#" + m.signature())
                    .collect(Collectors.toSet());
            var tests = semantic.extend(report.tests(), changedKeys,
                    recommender.recommend(report.tests(), changedKeys, report.impacts()));
            // Save everything or nothing.
            return transaction.execute(status -> {
                var saved = analyses.save(new ImpactAnalysis(user, repositoryId, name, base,
                        target, descriptions, ImpactRanker.rank(report.impacts()),
                        report.unresolved(), report.skippedFiles()));
                risks.save(new RiskPrediction(saved.getId(), risk));
                for (int i = 0; i < tests.size(); i++) {
                    recommendations.save(new TestRecommendation(saved.getId(), i, tests.get(i)));
                }
                return saved;
            });
        });
    }
}
