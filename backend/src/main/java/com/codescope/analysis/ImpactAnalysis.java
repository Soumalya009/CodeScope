package com.codescope.analysis;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "impact_analyses")
public class ImpactAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "repository_id")
    private UUID repositoryId;

    @Column(name = "repository_name", nullable = false, length = 200)
    private String repositoryName;

    @Column(name = "base_sha", nullable = false, length = 40)
    private String baseSha;

    @Column(name = "target_sha", nullable = false, length = 40)
    private String targetSha;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "changed_count", nullable = false)
    private int changedCount;

    @Column(name = "affected_count", nullable = false)
    private int affectedCount;

    @Column(nullable = false)
    private int unresolved;

    @Column(name = "skipped_files", nullable = false)
    private int skippedFiles;

    @ElementCollection
    @CollectionTable(name = "changed_methods", joinColumns = @JoinColumn(name = "analysis_id"))
    @OrderColumn(name = "position")
    @Column(name = "description", nullable = false, length = 2000)
    private List<String> changedMethods = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "affected_components", joinColumns = @JoinColumn(name = "analysis_id"))
    @OrderColumn(name = "position")
    private List<AffectedComponent> affected = new ArrayList<>();

    protected ImpactAnalysis() {
    }

    public ImpactAnalysis(UUID userId, UUID repositoryId, String repositoryName, String baseSha,
                          String targetSha, List<String> changed, List<AffectedComponent> affected,
                          int unresolved, int skippedFiles) {
        this.userId = userId;
        this.repositoryId = repositoryId;
        this.repositoryName = repositoryName;
        this.baseSha = baseSha;
        this.targetSha = targetSha;
        this.changedMethods = new ArrayList<>(changed);
        this.affected = new ArrayList<>(affected);
        this.changedCount = changed.size();
        this.affectedCount = affected.size();
        this.unresolved = unresolved;
        this.skippedFiles = skippedFiles;
    }

    public UUID getId() { return id; }
    public String getRepositoryName() { return repositoryName; }
    public String getBaseSha() { return baseSha; }
    public String getTargetSha() { return targetSha; }
    public Instant getCreatedAt() { return createdAt; }
    public int getChangedCount() { return changedCount; }
    public int getAffectedCount() { return affectedCount; }
    public int getUnresolved() { return unresolved; }
    public int getSkippedFiles() { return skippedFiles; }
    public List<String> getChangedMethods() { return changedMethods; }
    public List<AffectedComponent> getAffected() { return affected; }
}
