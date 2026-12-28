CREATE TABLE github_integrations (
    user_id           UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    github_login      VARCHAR(100)  NOT NULL,
    access_token_enc  VARCHAR(1000) NOT NULL,
    refresh_token_enc VARCHAR(1000),
    expires_at        TIMESTAMPTZ
);
