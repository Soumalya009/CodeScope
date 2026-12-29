package com.codescope.risk;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class RiskFactor {

    @Column(nullable = false, length = 60)
    private String name;

    @Column(nullable = false)
    private int points;

    @Column(name = "max_points", nullable = false)
    private int maxPoints;

    @Column(nullable = false, length = 300)
    private String detail;

    protected RiskFactor() {
    }

    RiskFactor(String name, int points, int maxPoints, String detail) {
        this.name = name;
        this.points = points;
        this.maxPoints = maxPoints;
        this.detail = detail;
    }

    public String getName() { return name; }
    public int getPoints() { return points; }
    public int getMaxPoints() { return maxPoints; }
    public String getDetail() { return detail; }
}
