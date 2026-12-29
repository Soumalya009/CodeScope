package com.codescope.graph;

import com.codescope.parsing.CallExtractor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jgrapht.Graphs;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.jgrapht.graph.EdgeReversedGraph;
import org.jgrapht.traverse.BreadthFirstIterator;
import org.springframework.stereotype.Component;

@Component
public class DependencyGraph {

    /** The path runs from the affected method down to the changed one. */
    public record Impact(String method, int distance, List<String> path) {
    }

    public List<Impact> dependents(Set<CallExtractor.Call> calls, Set<String> changed, int maxDepth) {
        var graph = new DefaultDirectedGraph<String, DefaultEdge>(DefaultEdge.class);
        for (var call : calls) {
            Graphs.addEdgeWithVertices(graph, call.caller(), call.callee());
        }
        var starts = changed.stream().filter(graph::containsVertex).sorted().toList();
        if (starts.isEmpty()) {
            return List.of();
        }
        // Walk the arrows backwards: from a changed method to whatever calls it.
        var search = new BreadthFirstIterator<>(new EdgeReversedGraph<>(graph), starts);
        var result = new ArrayList<Impact>();
        while (search.hasNext()) {
            String method = search.next();
            int distance = search.getDepth(method);
            if (distance == 0 || distance > maxDepth) {
                continue;
            }
            var path = new ArrayList<String>();
            for (String step = method; step != null; step = search.getParent(step)) {
                path.add(step);
            }
            result.add(new Impact(method, distance, path));
        }
        return result;
    }
}
