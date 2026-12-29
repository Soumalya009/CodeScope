package com.codescope.audit;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Access is limited to admins by the /api/admin/** security rule.
@RestController
public class AuditLogController {

    private final JdbcClient jdbc;

    public AuditLogController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/admin/audit-logs")
    public Map<String, List<Map<String, Object>>> logs(@RequestParam(defaultValue = "0") int page) {
        return Map.of("entries", jdbc.sql("""
                        SELECT l.id, l.action, l.status, l.created_at, u.email
                        FROM audit_logs l LEFT JOIN users u ON u.id = l.user_id
                        ORDER BY l.id DESC LIMIT 50 OFFSET :offset
                        """)
                .param("offset", Math.clamp(page, 0, 10_000) * 50)
                .query().listOfRows());
    }
}
