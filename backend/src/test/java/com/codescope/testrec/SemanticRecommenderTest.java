package com.codescope.testrec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SemanticRecommenderTest {

    private final SimilarityClient client = mock(SimilarityClient.class);
    private final SemanticRecommender semantic = new SemanticRecommender(client);

    @Test
    void addsOnlyTestsAboveTheMinimum() {
        when(client.match(List.of("p.Auth#login()"), List.of("p.ATest#cart()", "p.BTest#signIn()")))
                .thenReturn(List.of(new SimilarityClient.Match(0, 0, 0.1),
                        new SimilarityClient.Match(1, 0, 0.6)));

        var result = semantic.extend(Set.of("p.ATest#cart()", "p.BTest#signIn()"),
                Set.of("p.Auth#login()"), List.of());

        assertEquals(List.of("p.BTest#signIn()"),
                result.stream().map(TestRecommender.Suggestion::method).toList());
    }

    @Test
    void keepsExistingSuggestionsWhenTheServiceIsDown() {
        var existing = List.of(new TestRecommender.Suggestion("p.ATest#a()", "DIRECT", "r"));
        when(client.match(anyList(), anyList())).thenReturn(List.of());

        var result = semantic.extend(Set.of("p.ATest#a()", "p.BTest#b()"),
                Set.of("p.Auth#login()"), existing);

        assertEquals(existing, result);
    }

    @Test
    void ignoresTestHelpers() {
        semantic.extend(Set.of("p.ATest#a()"), Set.of("p.ATest#helper()"), List.of());

        verifyNoInteractions(client);
    }

    @Test
    void ignoresConstructors() {
        semantic.extend(Set.of("p.ATest#a()"), Set.of("p.Auth#Auth(String)"), List.of());

        verifyNoInteractions(client);
    }
}
