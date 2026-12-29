package com.codescope.analysis;

import com.codescope.graph.DependencyGraph;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

final class ImpactRanker {

    private ImpactRanker() {
    }

    /** Closest first, then methods that more affected methods pass through. */
    static List<AffectedComponent> rank(List<DependencyGraph.Impact> impacts) {
        var reach = new HashMap<String, Integer>();
        for (var impact : impacts) {
            var path = impact.path();
            for (String between : path.subList(1, path.size() - 1)) {
                reach.merge(between, 1, Integer::sum);
            }
        }
        return impacts.stream()
                .map(i -> new AffectedComponent(limit(i.method(), 2000), i.distance(),
                        reach.getOrDefault(i.method(), 0),
                        limit(String.join(" -> ", i.path()), 8000)))
                .sorted(Comparator.comparingInt(AffectedComponent::getDistance)
                        .thenComparing(AffectedComponent::getReach, Comparator.reverseOrder())
                        .thenComparing(AffectedComponent::getMethod))
                .limit(500)
                .toList();
    }

    static String limit(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }
}
