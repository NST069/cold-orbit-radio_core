CREATE TABLE track_analysis (
    track_file_id UUID PRIMARY KEY,
    audio_hash VARCHAR(64) NOT NULL,
    analysis_profile VARCHAR(32) NOT NULL,
    analyzer_version VARCHAR(32) NOT NULL,

    duration_seconds DOUBLE PRECISION,
    sample_rate INTEGER,
    channels SMALLINT,
    bit_rate INTEGER,
    codec VARCHAR(16),

    bpm DOUBLE PRECISION,
    bpm_confidence DOUBLE PRECISION,

    key VARCHAR(2),
    scale VARCHAR(16),
    key_strength DOUBLE PRECISION,

    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    error_code VARCHAR(32),
    error_message TEXT,
    next_retry_at TIMESTAMPTZ,
    retry_claimed_until TIMESTAMPTZ,
    processing_started_at TIMESTAMPTZ,
    analyzed_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_track_analysis_status
        CHECK (status IN ('PENDING', 'PROCESSING', 'COMPLETED', 'FAILED')),

    CONSTRAINT chk_track_analysis_attempt_count
        CHECK (attempt_count >= 0)
);

CREATE INDEX idx_track_analysis_pending
    ON track_analysis(updated_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_track_analysis_processing
    ON track_analysis(processing_started_at)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_track_analysis_retry
    ON track_analysis(next_retry_at)
    WHERE status = 'FAILED';
