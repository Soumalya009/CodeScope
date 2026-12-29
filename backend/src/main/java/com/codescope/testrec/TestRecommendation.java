package com.codescope.testrec;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "test_recommendations")
public class TestRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "analysis_id", nullable = false)
    private UUID analysisId;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 2000)
    private String method;

    @Column(nullable = false, length = 20)
    private String strength;

    @Column(nullable = false, length = 2500)
    private String reason;

    protected TestRecommendation() {
    }

    public TestRecommendation(UUID analysisId, int position, TestRecommender.Suggestion s) {
        this.analysisId = analysisId;
        this.position = position;
        this.method = cut(s.method(), 2000);
        this.strength = s.strength();
        this.reason = cut(s.reason(), 2500);
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    public String getMethod() { return method; }
    public String getStrength() { return strength; }
    public String getReason() { return reason; }
}
