from cor_analyzer.domain.models.retry_task import RetryTask
from cor_analyzer.infrastructure.redis.models.analyze_track_payload import (
    AnalyzeTrackPayload,
)
from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent
from cor_analyzer.infrastructure.redis.stream_publisher import RedisStreamPublisher
from uuid import uuid4
from datetime import datetime


class RedisAnalysisRequestPublisher:

    def __init__(
            self, 
            event_type: str, 
            publisher: RedisStreamPublisher
        ) -> None:
        self._event_type = event_type
        self._publisher = publisher

    def publish(self, task: RetryTask) -> None:
        payload = AnalyzeTrackPayload(
            track_file_id=task.track_file_id,
            storage_key=task.storage_key,
            audio_hash=task.audio_hash,
        )

        event = StreamEvent(
            event_id= uuid4(),
            event_type=self._event_type,
            created_at=int(datetime.now().timestamp()),
            expires_at=-1,
            payload=payload.to_dict(),
        )

        self._publisher.publish(event)