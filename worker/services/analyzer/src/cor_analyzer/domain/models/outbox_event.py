from dataclasses import dataclass
from datetime import datetime
from typing import Any
from uuid import UUID


@dataclass(frozen=True)
class OutboxEvent:
    event_id: UUID
    event_type: str
    destination: str
    aggregate_id: UUID
    payload: dict[str, Any]
    created_at: datetime
    expires_at: int = -1