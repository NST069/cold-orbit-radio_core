CREATE TABLE dj.strategy_requests (
    request_id UUID PRIMARY KEY,
    status VARCHAR(20) NOT NULL,
    strategy JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT strategy_requests_status_check
        CHECK (status IN ('PROCESSING', 'COMPLETED'))
);