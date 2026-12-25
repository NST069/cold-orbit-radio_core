CREATE TABLE dj.strategy_history (
    event_id UUID PRIMARY KEY,
    strategy_id UUID NOT NULL,
    strategy_name VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,

    started_at TIMESTAMPTZ NOT NULL,

    track_id UUID NOT NULL,
    artist VARCHAR(500) NOT NULL,
    title VARCHAR(500) NOT NULL,
    album VARCHAR(500) NOT NULL DEFAULT '',

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX strategy_history_started_at_idx
    ON dj.strategy_history (started_at DESC);

CREATE INDEX strategy_history_strategy_id_idx
    ON dj.strategy_history (strategy_id);


CREATE TABLE dj.posts (
    post_id UUID PRIMARY KEY,
    event_id UUID NOT NULL UNIQUE
        REFERENCES dj.strategy_history(event_id),

    strategy_id UUID NOT NULL,
    type VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED',

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    published_at TIMESTAMPTZ,

    CONSTRAINT posts_status_check
        CHECK (status IN ('GENERATED', 'PUBLISHED', 'FAILED'))
);

CREATE INDEX posts_created_at_idx
    ON dj.posts (created_at DESC);