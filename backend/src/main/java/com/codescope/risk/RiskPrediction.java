package com.codescope.risk;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "risk_predictions")
public class RiskPrediction {

    @Id
    @Column(name = "analysis_id")
    private UUID analysisId;

    @Column(nullable = false)
    private int score;

    @Column(name = "risk_level", nullable = false, length = 10)
    private String level;

    @Column(name = "model_version", nullable = false, length = 30)
    private String modelVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @ElementCollection
    @CollectionTable(name = "risk_factors", joinColumns = @JoinColumn(name = "analysis_id"))
    @OrderColumn(name = "position")
    private List<RiskFactor> factors = new ArrayList<>();

    protected RiskPrediction() {
    }

    public RiskPrediction(UUID analysisId, RiskEngine.Result result) {
        this.analysisId = analysisId;
        this.score = result.score();
        this.level = result.level();
        this.modelVersion = RiskEngine.VERSION;
        this.createdAt = Instant.now();
        this.factors = new ArrayList<>(result.factors());
    }

    public int getScore() { return score; }
    public String getLevel() { return level; }
    public String getModelVersion() { return modelVersion; }
    public Instant getCreatedAt() { return createdAt; }
    public List<RiskFactor> getFactors() { return factors; }
}
