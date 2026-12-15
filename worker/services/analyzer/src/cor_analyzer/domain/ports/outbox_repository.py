from datetime import timedelta
from typing import Protocol
from uuid import UUID

from cor_analyzer.domain.models.claimed_outbox_event import ClaimedOutboxEvent


class OutboxRepository(Protocol):

    def claim_batch(
        self,
        batch_size: int,
        claim_timeout: timedelta,
    ) -> list[ClaimedOutboxEvent]: ...

    def mark_published(
        self,
        event_id: UUID,
        claim_token: UUID,
    ) -> bool: ...

    def mark_failed(
        self,
        event_id: UUID,
        claim_token: UUID,
        error: str,
    ) -> None: ...