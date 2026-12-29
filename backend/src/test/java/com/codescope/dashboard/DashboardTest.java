package com.codescope.dashboard;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.codescope.analysis.ImpactAnalysis;
import com.codescope.analysis.ImpactAnalysisRepository;
import com.codescope.risk.RiskEngine;
import com.codescope.risk.RiskPrediction;
import com.codescope.risk.RiskPredictionRepository;
import com.codescope.user.User;
import com.codescope.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ImpactAnalysisRepository analyses;
    @Autowired RiskPredictionRepository risks;

    @Test
    void countsOnlyYourOwnData() throws Exception {
        var user = users.saveAndFlush(new User("dash-test@example.com", "hash", "Test"));
        var saved = analyses.saveAndFlush(new ImpactAnalysis(user.getId(), null, "o/r",
                "a".repeat(40), "b".repeat(40), List.of(), List.of(), 0, 0));
        risks.saveAndFlush(new RiskPrediction(saved.getId(),
                new RiskEngine.Result(70, "HIGH", List.of())));

        mvc.perform(get("/api/dashboard")
                        .with(jwt().jwt(j -> j.subject(user.getId().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analyses").value(1))
                .andExpect(jsonPath("$.riskDistribution[0].level").value("HIGH"))
                .andExpect(jsonPath("$.highRisk[0].score").value(70));
        mvc.perform(get("/api/dashboard")
                        .with(jwt().jwt(j -> j.subject(UUID.randomUUID().toString()))))
                .andExpect(jsonPath("$.analyses").value(0))
                .andExpect(jsonPath("$.recent").isEmpty());
    }
}
