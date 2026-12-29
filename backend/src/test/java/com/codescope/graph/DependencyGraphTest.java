package com.codescope.graph;

import static org.junit.jupiter.api.Assertions.*;

import com.codescope.parsing.CallExtractor.Call;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DependencyGraphTest {

    private final DependencyGraph graph = new DependencyGraph();

    // a calls b, b calls c, and c calls a again (a circle).
    private final Set<Call> calls = Set.of(new Call("a", "b"), new Call("b", "c"), new Call("c", "a"));

    @Test
    void followsIndirectCallersAndSurvivesCircles() {
        var result = graph.dependents(calls, Set.of("c"), 5);

        assertEquals(2, result.size());
        assertEquals(List.of("a", "b", "c"), result.get(1).path());
        assertEquals(2, result.get(1).distance());
    }

    @Test
    void stopsAtTheDepthLimit() {
        assertEquals(1, graph.dependents(calls, Set.of("c"), 1).size());
    }

    @Test
    void ignoresMethodsNobodyConnectsTo() {
        assertTrue(graph.dependents(calls, Set.of("z"), 5).isEmpty());
    }
}
