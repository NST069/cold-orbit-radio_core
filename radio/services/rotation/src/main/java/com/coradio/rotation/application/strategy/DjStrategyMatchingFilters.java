package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.model.TrackAudioFeatures;
import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.domain.model.strategy.DjStrategyFilters;
import com.coradio.rotation.domain.model.strategy.MetricRange;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DjStrategyMatchingFilters {

    boolean matchesFilters(
            TrackInfo track,
            DjStrategyFilters filters
    ) {
        TrackAudioFeatures features = track.audioFeatures();

        if (features == null) {
            return false;
        }

        return matches(features.bpm(), filters.bpm())
                && matches(features.danceability(), filters.danceability())
                && matches(features.integratedLoudness(), filters.integratedLoudness())
                && matches(features.loudnessRange(), filters.loudnessRange())
                && matches(features.dynamicComplexity(), filters.dynamicComplexity())
                && matches(features.brightness(), filters.brightness())
                && matches(features.bassRatio(), filters.bassRatio())
                && matches(features.onsetRate(), filters.onsetRate());
    }

    private boolean matches(Double value, MetricRange range) {
        if (range == null) {
            return true;
        }

        if (value == null) {
            return false;
        }

        return (range.min() == null || value >= range.min())
                && (range.max() == null || value <= range.max());
    }
}
