
from pathlib import Path

import essentia.standard as es

from cor_analyzer.domain.models.audio_features import AudioFeatures


class EssentiaAnalyzer:

    def analyze(self, file_path: Path) -> AudioFeatures:
        if not file_path.is_file():
            raise FileNotFoundError(file_path)

        audio, sample_rate, channels, _, bit_rate, codec = es.AudioLoader(
            filename=str(file_path),
            computeMD5=False,
        )()

        duration = len(audio) / sample_rate

        # Load mono audio and resample to 44100 Hz.
        analysis_audio = es.MonoLoader(
            filename=str(file_path),
            sampleRate=44100,
        )()

        # BPM estimation.
        bpm, _, bpm_confidence, _, _ = es.RhythmExtractor2013(
            method="multifeature",
        )(analysis_audio)

        # Key and scale estimation.
        key, scale, key_strength = es.KeyExtractor(
            profileType="edma",
            sampleRate=44100,
        )(analysis_audio)

        return AudioFeatures(
            duration_seconds=float(duration),
            sample_rate=int(sample_rate),
            channels=int(channels),
            bit_rate=int(bit_rate) if bit_rate > 0 else None,
            codec=codec,
            bpm=float(bpm),
            bpm_confidence=float(bpm_confidence),
            key=key,
            scale=scale,
            key_strength=float(key_strength),
        )
