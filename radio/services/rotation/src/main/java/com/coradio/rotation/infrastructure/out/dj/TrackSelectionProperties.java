package com.coradio.rotation.infrastructure.out.dj;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rotation.selection")
public record TrackSelectionProperties(
        String strategy,
        Harmonic harmonic
) {

    public record Harmonic(
            double bpmRange,
            double minBpmConfidence,
            double minKeyStrength,
            Camelot camelot
    ) {
    }

    public record Camelot(
            boolean allowSameKey,
            boolean allowAdjacent,
            boolean allowRelative
    ) {
    }
}
