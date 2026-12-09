from pathlib import Path
from typing import Protocol

from cor_analyzer.domain.models.audio_features import AudioFeatures


class AudioAnalyzer(Protocol):
    def analyze(self, file_path: Path) -> AudioFeatures: ...