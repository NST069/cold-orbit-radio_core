import json

from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent
from cor_analyzer.infrastructure.redis.redis_connection import RedisConnection


class RedisStreamPublisher:
    def __init__(
        self,
        connection: RedisConnection,
        stream_name: str,
    ) -> None:
        self._connection = connection
        self._stream_name = stream_name

    def publish(self, event: StreamEvent) -> str:
        fields = {
            "eventId": str(event.event_id),
            "type": event.event_type,
            "createdAt": str(event.created_at),
            "expiresAt": str(event.expires_at),
            "payload": json.dumps(
                event.payload, 
                ensure_ascii=False
            ),
        }

        message_id = self._connection.client.xadd(
            self._stream_name,
            fields,
        )

        return message_id