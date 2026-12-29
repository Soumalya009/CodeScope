CREATE TABLE repositories (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    github_id      BIGINT       NOT NULL,
    full_name      VARCHAR(200) NOT NULL,
    default_branch VARCHAR(255) NOT NULL,
    UNIQUE (user_id, github_id)
);
