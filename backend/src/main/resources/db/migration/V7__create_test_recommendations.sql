CREATE TABLE test_recommendations (
    id          UUID PRIMARY KEY,
    analysis_id UUID          NOT NULL REFERENCES impact_analyses (id) ON DELETE CASCADE,
    position    INTEGER       NOT NULL,
    method      VARCHAR(2000) NOT NULL,
    strength    VARCHAR(20)   NOT NULL,
    reason      VARCHAR(2500) NOT NULL
);
CREATE INDEX ix_recommendations_analysis ON test_recommendations (analysis_id, position);
