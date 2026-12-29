package com.codescope.risk;

import com.codescope.analysis.ImpactAnalysisRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RiskController {

    public record View(int score, String level, String modelVersion, Instant createdAt,
                       List<RiskFactor> factors) {
    }

    private final ImpactAnalysisRepository analyses;
    private final RiskPredictionRepository risks;

    public RiskController(ImpactAnalysisRepository analyses, RiskPredictionRepository risks) {
        this.analyses = analyses;
        this.risks = risks;
    }

    @GetMapping("/api/analysis/{id}/risk")
    @Transactional(readOnly = true)
    public View risk(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        analyses.findByIdAndUserId(id, UUID.fromString(jwt.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var risk = risks.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new View(risk.getScore(), risk.getLevel(), risk.getModelVersion(),
                risk.getCreatedAt(), List.copyOf(risk.getFactors()));
    }
}
