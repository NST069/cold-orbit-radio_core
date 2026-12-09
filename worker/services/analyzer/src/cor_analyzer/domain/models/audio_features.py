from dataclasses import dataclass


@dataclass(frozen=True)
class AudioFeatures:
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