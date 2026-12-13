CREATE TABLE analysis_outbox (
    id UUID PRIMARY KEY,
    event_type VARCHAR(64) NOT NULL,
    aggregate_id UUID NOT NULL,
    destination VARCHAR(128) NOT NULL,
    payload JSONB NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ,

    claimed_until TIMESTAMPTZ,
    claim_token UUID,

    attempt_count INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,

    CONSTRAINT chk_analysis_outbox_attempt_count
        CHECK (attempt_count >= 0)
);

CREATE INDEX idx_analysis_outbox_unpublished
    ON analysis_outbox(created_at)
    WHERE published_at IS NULL;