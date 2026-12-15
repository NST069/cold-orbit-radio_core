from dataclasses import dataclass

from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent


@dataclass(frozen=True)
class StreamMessage:
    message_id: str
    event: StreamEvent