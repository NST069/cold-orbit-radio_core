package com.coradio.rotation.application.service;

import com.coradio.rotation.domain.port.in.dj.DjStrategyRequestUseCase;
import com.coradio.rotation.domain.context.RecentTrack;
import com.coradio.rotation.domain.model.TrackAudioFeatures;
import com.coradio.rotation.domain.model.TrackSelectionResult;
import com.coradio.rotation.domain.model.strategy.out.CurrentDjStrategy;
import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.out.DjStrategyContext;
import com.coradio.rotation.domain.model.strategy.out.DjStrategyRequest;
import com.coradio.rotation.domain.model.strategy.SelectedTrack;
import com.coradio.rotation.domain.model.TrackInfo;
import com.coradio.rotation.application.config.QueueProperties;
import com.coradio.rotation.domain.context.NowPlayingStateContext;
import com.coradio.rotation.domain.context.RecentTracksStateContext;
import com.coradio.rotation.domain.enums.PlaybackStatus;
import com.coradio.rotation.domain.model.TrackQueueItem;
import com.coradio.rotation.domain.port.in.FillQueueUseCase;
import com.coradio.rotation.domain.port.out.strategy.TrackSelectionStrategy;
import com.coradio.rotation.domain.port.out.persistence.TrackCatalogPort;
import com.coradio.rotation.domain.port.out.persistence.TrackQueueRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class FillQueueService implements FillQueueUseCase {

    private final QueueProperties properties;

    private final TrackQueueRepositoryPort trackQueueRepository;

    private final TrackCatalogPort trackCatalogPort;

    private final TrackSelectionStrategy trackSelectionStrategy;

    private final RecentTracksStateContext recentTracksStateContext;

    private final NowPlayingStateContext nowPlayingStateContext;

    private final DjStrategyRequestUseCase djStrategyRequestUseCase;

    @Override
    public void fillQueue() {
        int queueSize = trackQueueRepository.countQueued();
        if (queueSize >= properties.targetSize()) return;

        int requiredTracks = properties.targetSize() - queueSize;

        List<TrackInfo> candidates = trackCatalogPort.findPlayableTracks();

        List<UUID> queuedTrackIds = trackQueueRepository.findActiveTrackIds();
        candidates.removeIf(track -> queuedTrackIds.contains(track.id()));

        Set<UUID> history = recentTracksStateContext.getRecentTrackIds(candidates.size());

        TrackInfo referenceTrack = findReferenceTrack();

        TrackSelectionResult result = trackSelectionStrategy.selectTracks(
                candidates,
                referenceTrack,
                requiredTracks,
                history
        );

        if (result.requestNewStrategy()) {
            djStrategyRequestUseCase.requestStrategy(
                    buildStrategyRequest(result.currentStrategy())
            );
        }

        List<SelectedTrack> selected = result.tracks();

        selected.stream()
                .map(selTrack -> new TrackQueueItem(
                        null,
                        selTrack.track().id(),
                        selTrack.strategyId(),
                        PlaybackStatus.CREATED,
                        null,
                        Instant.now(),
                        null))
                .forEach(trackQueueRepository::save);
        log.debug("Added {} tracks to queue", selected.size());
    }

    private TrackInfo findReferenceTrack() {
        return trackQueueRepository.findLastQueuedTrack()
                .flatMap(item -> trackCatalogPort.findById(item.trackId()))
                .orElse(nowPlayingStateContext.getCurrentTrack());
    }

    private DjStrategyRequest buildStrategyRequest(DjStrategy currentStrategy) {
        List<TrackAudioFeatures> recentTracks =
                recentTracksStateContext.getRecentHistory().stream()
                        .map(RecentTrack::trackId)
                        .map(trackCatalogPort::findById)
                        .flatMap(Optional::stream)
                        .map(TrackInfo::audioFeatures)
                        .filter(Objects::nonNull)
                        .toList();

        CurrentDjStrategy current = currentStrategy == null
                ? null
                : new CurrentDjStrategy(
                currentStrategy.id(),
                currentStrategy.tracksRemaining()
        );

        return new DjStrategyRequest(
                UUID.randomUUID(),
                new DjStrategyContext(current, recentTracks)
        );
    }

}
