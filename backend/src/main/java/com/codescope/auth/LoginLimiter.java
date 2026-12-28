package com.codescope.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class LoginLimiter {

    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private record Failures(int count, Instant until) {
    }

    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    void check(String key) {
        Failures f = failures.get(key);
        if (f != null && f.count() >= MAX_FAILURES && f.until().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many attempts. Try again later.");
        }
    }

    void fail(String key) {
        Instant now = Instant.now();
        if (failures.size() > 10_000) {
            failures.values().removeIf(f -> f.until().isBefore(now));
        }
        failures.merge(key, new Failures(1, now.plus(WINDOW)), (old, first) ->
                old.until().isBefore(now) ? first : new Failures(old.count() + 1, old.until()));
    }

    void reset(String key) {
        failures.remove(key);
    }
}
