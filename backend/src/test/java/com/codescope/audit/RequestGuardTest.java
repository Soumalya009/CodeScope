package com.codescope.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "app.limits.register=2")
@AutoConfigureMockMvc
@Transactional
class RequestGuardTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    private long registrations() {
        return jdbc.sql("SELECT count(*) FROM audit_logs WHERE action = 'REGISTER'")
                .query(Long.class).single();
    }

    @Test
    void limitsAndRecordsRegistration() throws Exception {
        long before = registrations();
        var request = post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}");

        mvc.perform(request).andExpect(status().isBadRequest());
        mvc.perform(request).andExpect(status().isBadRequest());
        mvc.perform(request).andExpect(status().isTooManyRequests());

        assertEquals(before + 2, registrations());
    }

    @Test
    void onlyAdminsReadTheAuditLog() throws Exception {
        mvc.perform(get("/api/admin/audit-logs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_DEVELOPER"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit-logs")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries").isArray());
    }
}
