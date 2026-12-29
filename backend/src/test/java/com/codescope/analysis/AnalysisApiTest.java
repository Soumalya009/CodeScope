package com.codescope.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.codescope.graph.DependencyGraph.Impact;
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
class AnalysisApiTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ImpactAnalysisRepository analyses;

    @Test
    void ranksCloserAndBusierMethodsFirst() {
        var result = ImpactRanker.rank(List.of(
                new Impact("a", 2, List.of("a", "c", "x")),
                new Impact("b", 1, List.of("b", "x")),
                new Impact("c", 1, List.of("c", "x"))));

        assertEquals(List.of("c", "b", "a"),
                result.stream().map(AffectedComponent::getMethod).toList());
    }

    @Test
    void onlyTheOwnerCanReadAnAnalysis() throws Exception {
        var owner = users.saveAndFlush(new User("analysis-test@example.com", "hash", "Test"));
        var saved = analyses.saveAndFlush(new ImpactAnalysis(owner.getId(), null, "o/r",
                "a".repeat(40), "b".repeat(40), List.of("MODIFIED C#go()"),
                List.of(new AffectedComponent("B#run()", 1, 0, "B#run() -> C#go()")), 0, 0));
        var me = jwt().jwt(j -> j.subject(owner.getId().toString()));
        var other = jwt().jwt(j -> j.subject(UUID.randomUUID().toString()));

        mvc.perform(get("/api/analysis/" + saved.getId()).with(me))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.affected[0].method").value("B#run()"));
        mvc.perform(get("/api/analysis/" + saved.getId()).with(other))
                .andExpect(status().isNotFound());
    }

    @Test
    void historyShowsOnlyYourOwn() throws Exception {
        var me = jwt().jwt(j -> j.subject(UUID.randomUUID().toString()));

        mvc.perform(get("/api/analysis").with(me))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }
}
