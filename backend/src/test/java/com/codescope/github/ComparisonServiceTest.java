package com.codescope.github;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ComparisonServiceTest {

    @Test
    void reusesAResultWhileTheRepositoryIsStillConnected() {
        var session = mock(RepositorySession.class);
        var store = mock(ConnectedRepositoryStore.class);
        var service = new ComparisonService(session, store, null, null, null);
        UUID user = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        String base = "a".repeat(40);
        String target = "b".repeat(40);
        var comparison = new ComparisonService.Comparison("o/r", List.of(), List.of(), null);
        when(session.<ComparisonService.Comparison>open(any(), any(), any(), any(), any()))
                .thenReturn(comparison);
        when(store.findByIdAndUserId(id, user))
                .thenReturn(Optional.of(mock(ConnectedRepository.class)));

        service.compare(user, id, base, target);
        assertSame(comparison, service.compare(user, id, base, target));
        verify(session, times(1)).open(any(), any(), any(), any(), any());

        // Once removed, it goes back through the ownership check.
        when(store.findByIdAndUserId(id, user)).thenReturn(Optional.empty());
        service.compare(user, id, base, target);
        verify(session, times(2)).open(any(), any(), any(), any(), any());
    }
}
