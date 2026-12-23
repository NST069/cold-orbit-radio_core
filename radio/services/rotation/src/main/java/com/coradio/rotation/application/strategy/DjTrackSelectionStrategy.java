package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.model.TrackSelectionResult;
import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.SelectedTrack;
import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.domain.port.out.strategy.TrackSelectionStrategy;
import com.coradio.rotation.domain.port.out.persistence.DjStrategyRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DjTrackSelectionStrategy implements TrackSelectionStrategy {

    private final DjStrategyRepositoryPort djStrategyRepository;
    private final HarmonicTrackSelection harmonicTrackSelection;
    private final DjStrategyMatchingFilters filters;

    @Override
    public TrackSelectionResult selectTracks(
            List<TrackInfo> candidates,
            TrackInfo referenceTrack,
            int count,
            Set<UUID> history
    ) {
        if (count <= 0 || candidates.isEmpty()) {
            return new TrackSelectionResult(List.of(), false, null);
        }

        Optional<DjStrategy> strategy = djStrategyRepository.findLatest();

        if (strategy.isEmpty()) {
            log.debug("No DJ strategy available, using harmonic selection");
            List<SelectedTrack> selected = wrapTracks(
                    harmonicTrackSelection.selectTracks(candidates, referenceTrack, count, history),
                    null
            );

            return new TrackSelectionResult(selected, true, null);
        }

        DjStrategy current = strategy.get();

        int availableQuota = current.tracksRemaining();

        if (availableQuota <= 0) {
            log.debug("DJ strategy {} quota exhausted", current.id());

            return new TrackSelectionResult(List.of(), true, current);
        }

        List<TrackInfo> filtered = candidates.stream()
                .filter(track -> filters.matchesFilters(track, current.filters()))
                .toList();

        log.debug(
                "DJ strategy {} candidates: total={}, matched={}, afterHistory={}",
                current.id(),
                candidates.size(),
                filtered.size(),
                filtered.stream()
                        .filter(track -> !history.contains(track.id()))
                        .count()
        );

        int requested = Math.min(count, availableQuota);

        List<TrackInfo> djSelected = harmonicTrackSelection.selectTracks(
                filtered,
                referenceTrack,
                requested,
                history
        );

        if (djSelected.isEmpty()) {
            log.debug(  "DJ strategy {} unavailable for current iteration, using harmonic fallback", current.id()  );
            List<SelectedTrack> selected = wrapTracks(
                    harmonicTrackSelection.selectTracks(candidates, referenceTrack, count, history),
                    null
            );
            return new TrackSelectionResult(selected, false, current);
        }

        int consumed = djStrategyRepository.consumeTracks(
                current.id(),
                djSelected.size()
        );

        if (consumed == 0) {
            log.debug("DJ strategy {} quota changed concurrently", strategy.get().id());
            return new TrackSelectionResult(List.of(), false, current);
        }

        boolean requestNewStrategy = consumed >= availableQuota;

        return new TrackSelectionResult(
                wrapTracks(djSelected, current.id()),
                requestNewStrategy,
                current
        );

    }

    private List<SelectedTrack> wrapTracks(
            List<TrackInfo> tracks,
            UUID strategyId
    ) {
        return tracks.stream()
                .map(track -> new SelectedTrack(track, strategyId))
                .toList();
    }
}
