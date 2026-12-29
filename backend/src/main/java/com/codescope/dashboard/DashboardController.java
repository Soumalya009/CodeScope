package com.codescope.dashboard;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {

    public record Dashboard(long repositories, long analyses,
                            List<Map<String, Object>> riskDistribution,
                            List<Map<String, Object>> recent,
                            List<Map<String, Object>> highRisk,
                            List<Map<String, Object>> frequentlyAffected,
                            List<Map<String, Object>> activity) {
    }

    private static final String ANALYSES = """
            SELECT a.id, a.repository_name AS repository, a.created_at, r.score, r.risk_level AS level
            FROM impact_analyses a LEFT JOIN risk_predictions r ON r.analysis_id = a.id
            WHERE a.user_id = :user %s
            ORDER BY a.created_at DESC LIMIT 5
            """;

    private final JdbcClient jdbc;

    public DashboardController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/dashboard")
    public Dashboard dashboard(@AuthenticationPrincipal Jwt jwt) {
        UUID user = UUID.fromString(jwt.getSubject());
        return new Dashboard(
                count("SELECT count(*) FROM repositories WHERE user_id = :user", user),
                count("SELECT count(*) FROM impact_analyses WHERE user_id = :user", user),
                rows("""
                        SELECT r.risk_level AS level, count(*) AS total
                        FROM risk_predictions r JOIN impact_analyses a ON a.id = r.analysis_id
                        WHERE a.user_id = :user GROUP BY r.risk_level
                        """, user),
                rows(ANALYSES.formatted(""), user),
                rows(ANALYSES.formatted("AND r.score >= 61"), user),
                rows("""
                        SELECT c.method, count(*) AS total
                        FROM affected_components c JOIN impact_analyses a ON a.id = c.analysis_id
                        WHERE a.user_id = :user
                        GROUP BY c.method ORDER BY total DESC, c.method LIMIT 5
                        """, user),
                rows("""
                        SELECT repository_name AS repository, count(*) AS total
                        FROM impact_analyses WHERE user_id = :user
                        GROUP BY repository_name ORDER BY total DESC LIMIT 5
                        """, user));
    }

    private long count(String sql, UUID user) {
        return jdbc.sql(sql).param("user", user).query(Long.class).single();
    }

    private List<Map<String, Object>> rows(String sql, UUID user) {
        return jdbc.sql(sql).param("user", user).query().listOfRows();
    }
}
