package com.codescope.analysis;

import com.codescope.github.ComparisonService;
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

    private final ComparisonService comparisons;
    private final ImpactAnalysisRepository analyses;
    private final RiskEngine riskEngine;
    private final RiskPredictionRepository risks;
    private final TransactionTemplate transaction;
    private final TestRecommender recommender;
    private final SemanticRecommender semantic;
    private final TestRecommendationRepository recommendations;

    public AnalysisService(ComparisonService comparisons,
                           ImpactAnalysisRepository analyses, RiskEngine riskEngine,
                           RiskPredictionRepository risks, TransactionTemplate transaction,
                           TestRecommender recommender, SemanticRecommender semantic,
                           TestRecommendationRepository recommendations) {
        this.comparisons = comparisons;
        this.analyses = analyses;
        this.riskEngine = riskEngine;
        this.risks = risks;
        this.transaction = transaction;
        this.recommender = recommender;
        this.semantic = semantic;
        this.recommendations = recommendations;
    }

    public ImpactAnalysis run(UUID user, UUID repositoryId, String base, String target) {
        var comparison = comparisons.compare(user, repositoryId, base, target);
        var files = comparison.files();
        var changed = comparison.methods();
        var report = comparison.impact();
        String name = comparison.repository();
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
    }
}
