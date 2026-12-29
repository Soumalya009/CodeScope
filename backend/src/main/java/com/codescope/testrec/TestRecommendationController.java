package com.codescope.testrec;

import com.codescope.analysis.ImpactAnalysisRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class TestRecommendationController {

    public record View(String method, String strength, String reason) {
    }

    private final ImpactAnalysisRepository analyses;
    private final TestRecommendationRepository recommendations;

    public TestRecommendationController(ImpactAnalysisRepository analyses,
                                        TestRecommendationRepository recommendations) {
        this.analyses = analyses;
        this.recommendations = recommendations;
    }

    @GetMapping("/api/analysis/{id}/tests")
    public List<View> tests(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        analyses.findByIdAndUserId(id, UUID.fromString(jwt.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return recommendations.findByAnalysisIdOrderByPosition(id).stream()
                .map(r -> new View(r.getMethod(), r.getStrength(), r.getReason()))
                .toList();
    }
}
