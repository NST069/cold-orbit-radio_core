from dataclasses import dataclass
from uuid import UUID

from cor_analyzer.domain.models.outbox_event import OutboxEvent


@dataclass(frozen=True)
class ClaimedOutboxEvent:
    event: OutboxEvent
    claim_token: UUID