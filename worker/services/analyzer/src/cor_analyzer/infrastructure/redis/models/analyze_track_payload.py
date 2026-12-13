from dataclasses import dataclass
from uuid import UUID
from typing import Any

@dataclass(frozen=True)
class AnalyzeTrackPayload:
    track_file_id: UUID
    storage_key: str
    audio_hash: str | None = None

    def to_dict(self) -> dict[str, Any]:
        return {
            "trackFileId": str(self.track_file_id),
            "storageKey": self.storage_key,
            "audioHash": self.audio_hash,
        }
    
    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> "AnalyzeTrackPayload":
        return cls(
            track_file_id=UUID(data["trackFileId"]),
            storage_key=data["storageKey"],
            audio_hash=data["audioHash"],
        )