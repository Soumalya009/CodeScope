package com.codescope.admin;

import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Access is limited to admins by the /api/admin/** security rule.
@RestController
public class StatisticsController {

    private final JdbcClient jdbc;

    public StatisticsController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/admin/statistics")
    public Map<String, Object> statistics() {
        return jdbc.sql("""
                SELECT (SELECT count(*) FROM users) AS users,
                       (SELECT count(*) FROM repositories) AS repositories,
                       (SELECT count(*) FROM impact_analyses) AS analyses,
                       (SELECT count(*) FROM github_integrations) AS github_connections
                """).query().singleRow();
    }
}
