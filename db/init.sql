CREATE TABLE IF NOT EXISTS metric_records (
    id          BIGSERIAL PRIMARY KEY,
    metric_name VARCHAR(255)     NOT NULL,
    value       DOUBLE PRECISION NOT NULL,
    unit        VARCHAR(32)      NOT NULL,
    level       VARCHAR(32)      NOT NULL,
    created_at  TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_metric_records_created_at ON metric_records (created_at);