package com.coradio.rotation.infrastructure.out.dj;

import com.coradio.rotation.domain.model.TrackAudioFeatures;
import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.domain.port.out.dj.TrackSelectionStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(
        prefix = "rotation.selection",
        name = "strategy",
        havingValue = "harmonic"
)
@RequiredArgsConstructor
@Slf4j
public class HarmonicTrackSelectionStrategy implements TrackSelectionStrategy {

    private final TrackSelectionProperties properties;
    private final RandomTrackSelection randomTrackSelection;
    private final CamelotKeyMapper camelotKeyMapper;

    @Override
    public List<TrackInfo> selectTracks(
            List<TrackInfo> candidates,
            TrackInfo referenceTrack,
            int count,
            Set<UUID> history
    ) {
        if (count <= 0) {
            return List.of();
        }

        if (referenceTrack == null) {
            log.debug("No reference, picking random");
            referenceTrack = selectRandom(candidates, List.of(), history);
        }

        List<TrackInfo> available = new ArrayList<>(candidates);
        available.removeIf(track -> history.contains(track.id()));

        List<TrackInfo> selected = new ArrayList<>();
        TrackInfo currentReference = referenceTrack;

        while (selected.size() < count && !available.isEmpty()) {

            TrackInfo nextTrack;

            if (currentReference == null || currentReference.audioFeatures() == null) {
                nextTrack = selectRandom(available, selected, history);
            } else {
                TrackInfo finalCurrentReference = currentReference;
                List<TrackInfo> compatible = available.stream()
                        .filter(track -> isCompatible(track, finalCurrentReference))
                        .toList();

                log.debug("Found {} compatible tracks to {} - {}", compatible.size(), currentReference.artist(), currentReference.title());

                if (compatible.isEmpty()) {
                    nextTrack = selectRandom(available, selected, history);
                } else {
                    nextTrack = compatible.get(
                            ThreadLocalRandom.current().nextInt(compatible.size())
                    );
                }
            }

            if (nextTrack == null) {
                break;
            }

            log.debug("Picked next track {} - {}", nextTrack.artist(), nextTrack.title());
            selected.add(nextTrack);
            available.remove(nextTrack);
            currentReference = nextTrack;
        }

        return selected;
    }

    private TrackInfo selectRandom(
            List<TrackInfo> available,
            List<TrackInfo> selected,
            Set<UUID> history
    ) {
        Set<UUID> excluded = new HashSet<>(history);
        selected.forEach(track -> excluded.add(track.id()));
        log.debug("Selecting random");
        return randomTrackSelection
                .randomSelect(available, 1, excluded)
                .stream()
                .findFirst()
                .orElse(null);
    }

    private boolean isCompatible(TrackInfo candidate, TrackInfo reference) {
        TrackAudioFeatures candidateFeatures = candidate.audioFeatures();
        TrackAudioFeatures referenceFeatures = reference.audioFeatures();

        if (candidateFeatures == null || referenceFeatures == null
                || candidateFeatures.bpm() == null
                || referenceFeatures.bpm() == null) {
            return false;
        }

        if (Math.abs(candidateFeatures.bpm() - referenceFeatures.bpm()) > properties.harmonic().bpmRange()) {
            return false;
        }

        return isHarmonicallyCompatible(candidateFeatures, referenceFeatures);
    }

    private boolean isHarmonicallyCompatible(
            TrackAudioFeatures candidate,
            TrackAudioFeatures reference
    ) {
        CamelotKeyMapper.CamelotKey candidateKey = camelotKeyMapper.toCamelotKey(
                candidate.key(), candidate.scale()
        );

        CamelotKeyMapper.CamelotKey referenceKey = camelotKeyMapper.toCamelotKey(
                reference.key(), reference.scale()
        );

        if (candidateKey == null || referenceKey == null) {
            return false;
        }

        if (candidateKey.equals(referenceKey)) {
            return properties.harmonic().camelot().allowSameKey();
        }

        if (candidateKey.major() == referenceKey.major()
                && isAdjacent(candidateKey.number(), referenceKey.number())) {
            return properties.harmonic().camelot().allowAdjacent();
        }

        return candidateKey.number() == referenceKey.number()
                && candidateKey.major() != referenceKey.major()
                && properties.harmonic().camelot().allowRelative();
    }

    private boolean isAdjacent(int first, int second) {
        int difference = Math.abs(first - second);
        return difference == 1 || difference == 11;
    }
}
