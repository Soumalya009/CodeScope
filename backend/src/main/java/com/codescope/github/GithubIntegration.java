package com.codescope.github;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "github_integrations")
public class GithubIntegration {

    @Id
    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "github_login", nullable = false, length = 100)
    private String githubLogin;

    @Column(name = "access_token_enc", nullable = false, length = 1000)
    private String accessTokenEnc;

    @Column(name = "refresh_token_enc", length = 1000)
    private String refreshTokenEnc;

    @Column(name = "expires_at")
    private Instant expiresAt;

    protected GithubIntegration() {
    }

    GithubIntegration(UUID userId, String login, String access, String refresh, Instant expiresAt) {
        this.userId = userId;
        this.githubLogin = login;
        this.accessTokenEnc = access;
        this.refreshTokenEnc = refresh;
        this.expiresAt = expiresAt;
    }

    String getGithubLogin() { return githubLogin; }
    String getRefreshTokenEnc() { return refreshTokenEnc; }
    Instant getExpiresAt() { return expiresAt; }
    String getAccessTokenEnc() { return accessTokenEnc; }
}

