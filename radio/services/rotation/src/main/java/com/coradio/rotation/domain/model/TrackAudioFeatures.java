package com.coradio.rotation.domain.model;

public record TrackAudioFeatures(
        Double bpm,
        Double bpmConfidence,
        String key,
        String scale,
        Double keyStrength
) {
}
