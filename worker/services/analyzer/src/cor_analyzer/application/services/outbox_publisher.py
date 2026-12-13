import logging
from datetime import timedelta

from cor_analyzer.domain.ports.outbox_repository import OutboxRepository
from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent
from cor_analyzer.infrastructure.redis.stream_publisher import RedisStreamPublisher

logger = logging.getLogger(__name__)


class OutboxPublisher:
    def __init__(
        self,
        repository: OutboxRepository,
        publishers: dict[str, RedisStreamPublisher],
        batch_size: int,
        claim_timeout: timedelta,
    ) -> None:
        self._repository = repository
        self._publishers = publishers
        self._batch_size = batch_size
        self._claim_timeout = claim_timeout

    def execute(self) -> int:
        events = self._repository.claim_batch(
            batch_size=self._batch_size,
            claim_timeout=self._claim_timeout,
        )

        published_count = 0

        for claimed_event in events:
            event = claimed_event.event

            stream_event = StreamEvent(
                event_id=event.event_id,
                event_type=event.event_type,
                created_at=int(event.created_at.timestamp()),
                expires_at=event.expires_at,
                payload=event.payload,
            )

            publisher = self._publishers.get(event.destination)

            if publisher is None:
                error = f"Unknown outbox destination: {event.destination}"

                self._repository.mark_failed(
                    event_id=event.event_id,
                    claim_token=claimed_event.claim_token,
                    error=error,
                )

                logger.error(
                    "Failed to publish outbox event %s: %s",
                    event.event_id,
                    error,
                )
                continue

            try:
                publisher.publish(stream_event)
                logger.debug(
                    "Published event %s to %s",
                    event.event_id,
                    event.destination,
                )
            except Exception as error:
                logger.exception(
                    "Failed to publish outbox event %s",
                    event.event_id,
                )

                self._repository.mark_failed(
                    event_id=event.event_id,
                    claim_token=claimed_event.claim_token,
                    error=str(error),
                )
                continue

            marked = self._repository.mark_published(
                event_id=event.event_id,
                claim_token=claimed_event.claim_token,
            )

            if not marked:
                logger.warning(
                    "Outbox event %s was published but claim was lost",
                    event.event_id,
                )
                continue

            published_count += 1

        return published_count