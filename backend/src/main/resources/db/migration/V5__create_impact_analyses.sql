CREATE TABLE impact_analyses (
    id              UUID PRIMARY KEY,
    user_id         UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    repository_id   UUID         REFERENCES repositories (id) ON DELETE SET NULL,
    repository_name VARCHAR(200) NOT NULL,
    base_sha        VARCHAR(40)  NOT NULL,
    target_sha      VARCHAR(40)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    changed_count   INTEGER      NOT NULL,
    affected_count  INTEGER      NOT NULL,
    unresolved      INTEGER      NOT NULL,
    skipped_files   INTEGER      NOT NULL
);
CREATE INDEX ix_analyses_user ON impact_analyses (user_id, created_at DESC);

CREATE TABLE changed_methods (
    analysis_id UUID          NOT NULL REFERENCES impact_analyses (id) ON DELETE CASCADE,
    position    INTEGER       NOT NULL,
    description VARCHAR(2000) NOT NULL,
    PRIMARY KEY (analysis_id, position)
);

CREATE TABLE affected_components (
    analysis_id UUID          NOT NULL REFERENCES impact_analyses (id) ON DELETE CASCADE,
    position    INTEGER       NOT NULL,
    method      VARCHAR(2000) NOT NULL,
    distance    INTEGER       NOT NULL,
    reach       INTEGER       NOT NULL,
    path        VARCHAR(8000) NOT NULL,
    PRIMARY KEY (analysis_id, position)
);
