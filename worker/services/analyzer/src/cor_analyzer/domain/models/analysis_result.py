from dataclasses import dataclass
from uuid import UUID


@dataclass(frozen=True)
class AnalysisResult:
    track_file_id: UUID
    audio_hash: str
    analysis_profile: str
    analyzer_version: str

    duration_seconds: float
    sample_rate: int
    channels: int
    bit_rate: int | None
    codec: str

    bpm: float
    bpm_confidence: float

    key: str
    scale: str
    key_strength: float