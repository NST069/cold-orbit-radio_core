from dataclasses import dataclass


@dataclass(frozen=True)
class AnalysisConfig:
    profile: str
    version: str
    max_attempts: int
    retry_delay_seconds: int

@dataclass(frozen=True)
class OutboxConfig:
    batch_size: int
    claim_timeout_seconds: int
    poll_interval_seconds: int

@dataclass(frozen=True)
class RedisStreamConfig:
    name: str
    consumer_group: str
    consumer_name: str
    event_type: str
    batch_size: int
    block_timeout_ms: int
    reclaim_idle_time_ms: int

@dataclass(frozen=True)
class RedisStatusStreamConfig:
    name: str
    event_type: str

@dataclass(frozen=True)
class RetrySchedulerConfig:
    interval_seconds: int
    batch_size: int
    claim_timeout_seconds: int

@dataclass(frozen=True)
class MissingAnalysisSchedulerConfig:
    interval_seconds: int
    batch_size: int

@dataclass(frozen=True)
class AppConfig:
    name: str
    analysis: AnalysisConfig
    outbox_config: OutboxConfig
    redis_stream: RedisStreamConfig
    redis_status_stream: RedisStatusStreamConfig
    retry_scheduler: RetrySchedulerConfig
    missing_analysis_scheduler: MissingAnalysisSchedulerConfig