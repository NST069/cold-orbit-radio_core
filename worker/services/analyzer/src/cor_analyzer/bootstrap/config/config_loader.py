
from pathlib import Path

import yaml

from cor_analyzer.bootstrap.config.app_config import (
    AnalysisConfig,
    AppConfig,
    OutboxConfig,
    RedisStreamConfig,
    RedisStatusStreamConfig,
    RetrySchedulerConfig,
    MissingAnalysisSchedulerConfig,
)


def load_config(path: Path) -> AppConfig:
    with path.open(encoding="utf-8") as file:
        data = yaml.safe_load(file)

    app = data["app"]
    analysis = app["analysis"]
    outbox = app["outbox"]
    redis_stream = app["redis"]["stream"]
    redis_status_stream = app["redis"]["status-stream"]
    missing_analysis_scheduler = app["missing-analysis-scheduler"]

    return AppConfig(
        name=app["name"],
        analysis=AnalysisConfig(
            profile=analysis["profile"],
            version=analysis["version"],
            max_attempts=analysis["max-attempts"],
            retry_delay_seconds=analysis["retry-delay-seconds"],
        ),
        outbox_config=OutboxConfig(
            batch_size=outbox["batch-size"],
            claim_timeout_seconds=outbox["claim-timeout-seconds"],
            poll_interval_seconds=outbox["poll-interval-seconds"],
        ),
        redis_stream=RedisStreamConfig(
            name=redis_stream["name"],
            consumer_group=redis_stream["consumer-group"],
            consumer_name=redis_stream["consumer-name"],
            event_type=redis_stream["event-type"],
            batch_size=redis_stream["batch-size"],
            block_timeout_ms=redis_stream["block-timeout-ms"],
            reclaim_idle_time_ms=redis_stream["reclaim-idle-time-ms"],
        ),
        redis_status_stream=RedisStatusStreamConfig(
            name=redis_status_stream["name"],
            event_type=redis_status_stream["event-type"],
        ),
        retry_scheduler=RetrySchedulerConfig(
            interval_seconds=data["app"]["retry-scheduler"]["interval-seconds"],
            batch_size=data["app"]["retry-scheduler"]["batch-size"],
            claim_timeout_seconds=data["app"]["retry-scheduler"]["claim-timeout-seconds"],
        ),
        missing_analysis_scheduler=MissingAnalysisSchedulerConfig(
            interval_seconds=missing_analysis_scheduler["interval-seconds"],
            batch_size=missing_analysis_scheduler["batch-size"],
        ),
    )
