package com.codescope.analysis;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class AffectedComponent {

    @Column(nullable = false, length = 2000)
    private String method;

    @Column(nullable = false)
    private int distance;

    @Column(nullable = false)
    private int reach;

    @Column(nullable = false, length = 8000)
    private String path;

    protected AffectedComponent() {
    }

    public AffectedComponent(String method, int distance, int reach, String path) {
        this.method = method;
        this.distance = distance;
        this.reach = reach;
        this.path = path;
    }

    public String getMethod() { return method; }
    public int getDistance() { return distance; }
    public int getReach() { return reach; }
    public String getPath() { return path; }
}
