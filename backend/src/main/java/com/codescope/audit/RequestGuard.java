package com.codescope.audit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

@Component
public class RequestGuard implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestGuard.class);

    private static final Map<String, String> AUDITED = Map.of(
            "POST /api/auth/register", "REGISTER",
            "POST /api/auth/reset-password", "RESET_PASSWORD",
            "POST /api/auth/login", "LOGIN",
            "POST /api/auth/google", "LOGIN",
            "POST /api/auth/logout", "LOGOUT",
            "PUT /api/users/me/password", "CHANGE_PASSWORD",
            "GET /api/github/callback", "CONNECT_GITHUB",
            "DELETE /api/github/disconnect", "DISCONNECT_GITHUB",
            "DELETE /api/repositories/{id}", "REMOVE_REPOSITORY",
            "POST /api/analysis", "RUN_ANALYSIS");

    private static final Set<String> HEAVY = Set.of(
            "POST /api/analysis",
            "GET /api/repositories/{id}/overview");

    private record Window(int count, Instant ends) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final JdbcClient jdbc;
    private final int registerLimit;
    private final int heavyLimit;

    public RequestGuard(JdbcClient jdbc,
                        @Value("${app.limits.register:20}") int registerLimit,
                        @Value("${app.limits.heavy:60}") int heavyLimit) {
        this.jdbc = jdbc;
        this.registerLimit = registerLimit;
        this.heavyLimit = heavyLimit;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String route = route(request);
        if (route.equals("POST /api/auth/register")) {
            count("register|" + request.getRemoteAddr(), registerLimit, 3600);
        } else if (route.equals("POST /api/auth/forgot-password")) {
            count("forgot|" + request.getRemoteAddr(), 5, 3600);
        } else if (HEAVY.contains(route) && userId(request) != null) {
            count("heavy|" + userId(request), heavyLimit, 600);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        String action = AUDITED.get(route(request));
        if (action == null) {
            return;
        }
        try {
            jdbc.sql("INSERT INTO audit_logs (user_id, action, status, ip_address) "
                            + "VALUES (:user, :action, :status, :ip)")
                    .param("user", userId(request), java.sql.Types.OTHER)
                    .param("action", action)
                    .param("status", response.getStatus())
                    .param("ip", request.getRemoteAddr())
                    .update();
        } catch (RuntimeException e) {
            log.warn("Could not write audit log for {}", action, e);
        }
    }

    private void count(String key, int limit, int seconds) {
        Instant now = Instant.now();
        if (windows.size() > 10_000) {
            windows.values().removeIf(w -> w.ends().isBefore(now));
        }
        Window window = windows.merge(key, new Window(1, now.plusSeconds(seconds)), (old, fresh) ->
                old.ends().isBefore(now) ? fresh : new Window(old.count() + 1, old.ends()));
        if (window.count() > limit) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many requests. Try again later.");
        }
    }

    private static String route(HttpServletRequest request) {
        return request.getMethod() + " "
                + request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
    }

    private static UUID userId(HttpServletRequest request) {
        if (request.getAttribute("auditUser") instanceof UUID id) {
            return id;
        }
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            try {
                return UUID.fromString(jwt.getSubject());
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }
}

