package com.codescope.github;

import com.codescope.diff.DiffService;
import com.codescope.parsing.CallerService;
import com.codescope.parsing.ChangedMethodService;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Compares two commits and keeps recent results, so saving does not repeat the work. */
@Service
public class ComparisonService {

    public record Comparison(String repository, List<DiffService.FileChange> files,
                             List<ChangedMethodService.FileMethods> methods,
                             CallerService.Report impact) {
    }

    private static final int MAX_ENTRIES = 10;
    private static final Duration KEEP = Duration.ofMinutes(10);

    private record Key(UUID user, UUID repository, String base, String target) {
    }

    private record Entry(Comparison comparison, Instant expires) {
    }

    // Least recently used entries are dropped first, to limit memory use.
    private final Map<Key, Entry> recent = Collections.synchronizedMap(
            new LinkedHashMap<Key, Entry>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Key, Entry> eldest) {
                    return size() > MAX_ENTRIES;
                }
            });

    private final RepositorySession session;
    private final ConnectedRepositoryStore store;
    private final DiffService diffs;
    private final ChangedMethodService methods;
    private final CallerService callers;

    ComparisonService(RepositorySession session, ConnectedRepositoryStore store, DiffService diffs,
                      ChangedMethodService methods, CallerService callers) {
        this.session = session;
        this.store = store;
        this.diffs = diffs;
        this.methods = methods;
        this.callers = callers;
    }

    public Comparison compare(UUID user, UUID id, String base, String target) {
        var key = new Key(user, id, base, target);
        var entry = recent.get(key);
        // A repository that has been removed must not be served from memory.
        if (entry != null && entry.expires().isAfter(Instant.now())
                && store.findByIdAndUserId(id, user).isPresent()) {
            return entry.comparison();
        }
        Comparison result = session.open(user, id, base, target, (repo, name) -> {
            var files = diffs.compare(repo, base, target);
            var changed = methods.analyse(repo, base, target, files);
            return new Comparison(name, files, changed,
                    callers.report(repo, base, target, changed));
        });
        recent.put(key, new Entry(result, Instant.now().plus(KEEP)));
        return result;
    }
}
