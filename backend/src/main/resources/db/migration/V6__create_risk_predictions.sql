CREATE TABLE risk_predictions (
    analysis_id   UUID PRIMARY KEY REFERENCES impact_analyses (id) ON DELETE CASCADE,
    score         INTEGER     NOT NULL CHECK (score BETWEEN 0 AND 100),
    risk_level    VARCHAR(10) NOT NULL,
    model_version VARCHAR(30) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL
);

CREATE TABLE risk_factors (
    analysis_id UUID         NOT NULL REFERENCES risk_predictions (analysis_id) ON DELETE CASCADE,
    position    INTEGER      NOT NULL,
    name        VARCHAR(60)  NOT NULL,
    points      INTEGER      NOT NULL,
    max_points  INTEGER      NOT NULL,
    detail      VARCHAR(300) NOT NULL,
    PRIMARY KEY (analysis_id, position)
);
