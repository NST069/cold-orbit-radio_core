from datetime import datetime, timezone
from uuid import uuid4

from cor_analyzer.domain.models.analysis_status_event import (
    AnalysisStatusEvent,
)
from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent
from cor_analyzer.infrastructure.redis.stream_publisher import (
    RedisStreamPublisher,
)


class RedisAnalysisStatusPublisher:

    def __init__(
            self, 
            event_type: str, 
            publisher: RedisStreamPublisher
        ) -> None:
        self._event_type = event_type
        self._publisher = publisher

    def publish(self, event: AnalysisStatusEvent) -> str:
        stream_event = StreamEvent(
            event_id=uuid4(),
            event_type=self._event_type,
            created_at=int(datetime.now(timezone.utc).timestamp()),
            expires_at=-1,
            payload={
                "trackFileId": str(event.track_file_id),
                "audioHash": event.audio_hash,
                "status": event.status.value,
                "errorCode": (
                    event.error_code.value
                    if event.error_code is not None
                    else None
                ),
                "errorMessage": event.error_message,
            },
        )

        return self._publisher.publish(stream_event)