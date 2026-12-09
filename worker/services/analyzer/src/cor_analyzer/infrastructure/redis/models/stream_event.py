from dataclasses import dataclass
from typing import Any
from uuid import UUID


@dataclass(frozen=True)
class StreamEvent:
    event_id: UUID
    event_type: str
    created_at: int
    expires_at: int
    payload: dict[str, Any]