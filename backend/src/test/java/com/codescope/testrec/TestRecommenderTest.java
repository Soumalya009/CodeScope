package com.codescope.testrec;

import static org.junit.jupiter.api.Assertions.*;

import com.codescope.graph.DependencyGraph.Impact;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TestRecommenderTest {

    private final TestRecommender recommender = new TestRecommender();

    @Test
    void ranksCallLinksAboveNameMatches() {
        var result = recommender.recommend(
                Set.of("p.FooTest#byName()", "p.BarTest#calls()"),
                Set.of("p.Foo#run()"),
                List.of(new Impact("p.BarTest#calls()", 1,
                        List.of("p.BarTest#calls()", "p.Foo#run()"))));

        assertEquals(List.of("DIRECT", "NAME MATCH"),
                result.stream().map(TestRecommender.Suggestion::strength).toList());
    }

    @Test
    void neverInventsTests() {
        var result = recommender.recommend(Set.of(), Set.of("p.Foo#run()"),
                List.of(new Impact("p.Helper#go()", 1, List.of("p.Helper#go()", "p.Foo#run()"))));

        assertTrue(result.isEmpty());
    }
}
