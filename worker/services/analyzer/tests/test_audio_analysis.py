from pathlib import Path

import pytest

from cor_analyzer.infrastructure.audio.essentia_analyzer import (
    EssentiaAnalyzer,
)

AUDIO_DIR = Path(__file__).parent / "fixtures" / "audio"


@pytest.mark.parametrize("extension", ["mp3", "flac"])
def test_audio_analysis(extension: str) -> None:
    file_path = AUDIO_DIR / f"sample.{extension}"

    assert file_path.is_file(), f"Test audio file not found: {file_path}"

    analyzer = EssentiaAnalyzer()
    result = analyzer.analyze(file_path)

    assert result.duration_seconds > 0
    assert result.sample_rate > 0
    assert result.channels > 0
    assert result.codec

    assert result.bpm >= 0
    assert result.bpm_confidence >= 0
    assert result.key
    assert result.scale
    assert result.key_strength >= 0

    print(f"\n{extension.upper()}: {result}")
