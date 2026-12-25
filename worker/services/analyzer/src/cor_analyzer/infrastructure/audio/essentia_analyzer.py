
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

        # Danceability.
        danceability, _ = es.Danceability(
            sampleRate=44100,
        )(analysis_audio)

        # EBU R128 loudness.
        # Requires stereo audio.
        _, _, integrated_loudness, loudness_range = es.LoudnessEBUR128(
            sampleRate=sample_rate,
            startAtZero=True,
        )(audio)

        # Dynamic complexity.
        dynamic_complexity, _ = es.DynamicComplexity(
            sampleRate=44100,
        )(analysis_audio)

        # Spectral features.
        frame_size = 2048
        hop_size = 512

        windowing = es.Windowing(type="hann")
        spectrum = es.Spectrum(size=frame_size)

        spectral_centroid = es.Centroid(
            range=44100 / 2,
        )

        bass_energy_ratio = es.EnergyBandRatio(
            sampleRate=44100,
            startFrequency=20,
            stopFrequency=150,
        )

        brightness_values = []
        bass_ratio_values = []

        for frame in es.FrameGenerator(
            analysis_audio,
            frameSize=frame_size,
            hopSize=hop_size,
            startFromZero=True,
        ):
            windowed_frame = windowing(frame)
            frame_spectrum = spectrum(windowed_frame)

            brightness_values.append(
                spectral_centroid(frame_spectrum)
            )

            bass_ratio_values.append(
                bass_energy_ratio(frame_spectrum)
            )

        brightness = (
            sum(brightness_values) / len(brightness_values)
            if brightness_values else 0.0
        )

        bass_ratio = (
            sum(bass_ratio_values) / len(bass_ratio_values)
            if bass_ratio_values else 0.0
        )

        # Onset rate.
        _, onset_rate = es.OnsetRate()(analysis_audio)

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
            danceability=float(danceability),
            integrated_loudness=float(integrated_loudness),
            loudness_range=float(loudness_range),
            dynamic_complexity=float(dynamic_complexity),
            brightness=float(brightness),
            bass_ratio=float(bass_ratio),
            onset_rate=float(onset_rate),
        )
