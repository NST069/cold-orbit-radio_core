from dataclasses import dataclass
from uuid import UUID


@dataclass(frozen=True)
class AnalyzeTrackCommand:
    track_file_id: UUID
    storage_key: str
    audio_hash: str | None = None