package com.codescope.github;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "repositories")
class ConnectedRepository {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "github_id", nullable = false)
    private long githubId;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(name = "default_branch", nullable = false)
    private String defaultBranch;

    protected ConnectedRepository() {
    }

    ConnectedRepository(UUID userId, long githubId, String fullName, String defaultBranch) {
        this.userId = userId;
        this.githubId = githubId;
        this.fullName = fullName;
        this.defaultBranch = defaultBranch;
    }

    UUID getId() { return id; }
    String getFullName() { return fullName; }
    String getDefaultBranch() { return defaultBranch; }
}
