package com.codescope.testrec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class SemanticRecommender {

    static final double MINIMUM = 0.30;

    private final SimilarityClient client;

    public SemanticRecommender(SimilarityClient client) {
        this.client = client;
    }

    /** Adds tests similar in meaning to the changed methods, after the ones found in code. */
    public List<TestRecommender.Suggestion> extend(Set<String> tests, Set<String> changed,
                                                   List<TestRecommender.Suggestion> found) {
        var known = found.stream().map(TestRecommender.Suggestion::method)
                .collect(Collectors.toSet());
        // Fields and class headers are not behaviour, so they are left out of name matching.
        var queries = changed.stream().filter(m -> !m.contains("#field ") && !m.endsWith("#declaration"))
                .filter(m -> !tests.contains(m) && !m.split("#")[0].matches(".*Tests?")
                        && !m.matches("(?:.*\\.)?(\\w+)#\\1\\(.*"))
                .sorted().limit(200).map(SemanticRecommender::cut).toList();
        var candidates = tests.stream().filter(t -> !known.contains(t))
                .sorted().limit(1000).toList();
        var result = new ArrayList<>(found);
        if (queries.isEmpty() || candidates.isEmpty()) {
            return result;
        }
        client.match(queries, candidates.stream().map(SemanticRecommender::cut).toList()).stream()
                .filter(m -> m.score() >= MINIMUM)
                .sorted(Comparator.comparingDouble(SimilarityClient.Match::score).reversed())
                .limit(10)
                .forEach(m -> result.add(new TestRecommender.Suggestion(
                        candidates.get(m.candidate()), "SIMILAR",
                        String.format(Locale.ROOT, "Name is similar in meaning to %s (score %.2f). "
                                + "No code link was found.", queries.get(m.query()), m.score()))));
        return result;
    }

    private static String cut(String text) {
        return text.length() <= 2000 ? text : text.substring(0, 2000);
    }
}

