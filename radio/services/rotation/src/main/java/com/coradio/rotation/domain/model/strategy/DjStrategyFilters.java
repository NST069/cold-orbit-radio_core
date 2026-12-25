package com.coradio.rotation.domain.model.strategy;

public record DjStrategyFilters(
        MetricRange bpm,
        MetricRange danceability,
        MetricRange integratedLoudness,
        MetricRange loudnessRange,
        MetricRange dynamicComplexity,
        MetricRange brightness,
        MetricRange bassRatio,
        MetricRange onsetRate
) {
}
