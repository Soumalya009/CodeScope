package com.codescope.testrec;

import com.codescope.graph.DependencyGraph.Impact;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class TestRecommender {

    public record Suggestion(String method, String strength, String reason) {
    }

    public List<Suggestion> recommend(Set<String> tests, Set<String> changed, List<Impact> impacts) {
        var found = new LinkedHashMap<String, Suggestion>();
        for (Impact i : impacts) {
            if (i.distance() == 1 && tests.contains(i.method())) {
                add(found, i.method(), "DIRECT", "Calls the changed method " + last(i) + ".");
            }
        }
        changed.stream().filter(tests::contains).sorted().forEach(test ->
                add(found, test, "CHANGED", "This test was changed between the two commits."));
        for (Impact i : impacts) {
            if (i.distance() > 1 && tests.contains(i.method())) {
                add(found, i.method(), "INDIRECT",
                        "Reaches " + last(i) + " through " + i.distance() + " calls.");
            }
        }
        var changedClasses = changed.stream()
                .filter(key -> !tests.contains(key))
                .map(TestRecommender::simpleClass)
                .distinct().sorted().toList();
        for (String test : tests.stream().sorted().toList()) {
            String testClass = simpleClass(test);
            for (String name : changedClasses) {
                if (testClass.equals(name + "Test") || testClass.equals(name + "Tests")) {
                    add(found, test, "NAME MATCH", "Its class is named after " + name
                            + ", which changed. No call link was found.");
                }
            }
        }
        return found.values().stream().limit(100).toList();
    }

    private static void add(LinkedHashMap<String, Suggestion> found, String method,
                            String strength, String reason) {
        found.putIfAbsent(method, new Suggestion(method, strength, reason));
    }

    private static String last(Impact impact) {
        return impact.path().get(impact.path().size() - 1);
    }

    private static String simpleClass(String key) {
        String type = key.split("#")[0];
        return type.substring(type.lastIndexOf('.') + 1);
    }
}
