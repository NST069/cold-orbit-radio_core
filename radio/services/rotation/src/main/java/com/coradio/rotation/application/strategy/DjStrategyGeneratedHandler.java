package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.in.DjStrategyGeneratedEvent;
import com.coradio.rotation.domain.model.strategy.in.GeneratedDjStrategy;
import com.coradio.rotation.domain.port.in.DjStrategyGeneratedHandlerPort;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import com.coradio.rotation.domain.port.out.persistence.DjStrategyRepositoryPort;
import com.coradio.rotation.domain.port.out.persistence.TrackCatalogPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DjStrategyGeneratedHandler implements DjStrategyGeneratedHandlerPort {

    private final DjStrategyRepositoryPort djStrategyRepository;
    private final DjStrategyGeneratedMapper mapper;
    private final TrackCatalogPort trackCatalog;
    private final DjStrategyMatchingFilters filters;
    private final DjRequestRepositoryPort djRequestRepository;

    private static final List<DjRequestStatus> ACCEPTED_STATUSES = List.of(
            DjRequestStatus.QUEUED,
            DjRequestStatus.WAITING_RESPONSE
    );

    @Transactional
    public void handle(DjStrategyGeneratedEvent event) {
        Instant completedAt = Instant.now();

        int completed = djRequestRepository.completeRequest(
                event.requestId(),
                DjRequestType.STRATEGY,
                ACCEPTED_STATUSES,
                DjRequestStatus.SUCCEEDED,
                null,
                null,
                null,
                completedAt
        );

        if (completed == 0) {
            log.warn("DJ strategy response ignored: requestId={}, request not waiting for response", event.requestId());
            return;
        }

        GeneratedDjStrategy generated = event.strategy();

        if (djStrategyRepository.findById(generated.strategyId()).isPresent()) {
            log.debug("DJ strategy {} already exists, skipping", generated.strategyId());
            return;
        }

        long found = trackCatalog.findPlayableTracks().stream()
                .filter(track -> filters.matchesFilters(track, generated.filters()))
                .count();

        if (found <= 0) {
            log.debug("No entries for DJ strategy {}, skipping", generated.strategyId());
            return;
        }

        int actualValidForTracks = (int) Math.min(generated.validForTracks(), found);

        GeneratedDjStrategy adjusted = new GeneratedDjStrategy(
                generated.strategyId(),
                generated.name(),
                generated.description(),
                generated.mood(),
                actualValidForTracks,
                generated.filters()
        );

        DjStrategy strategy = mapper.toDomain(adjusted);
        djStrategyRepository.save(strategy);

        log.info(
                "DJ strategy generated and saved: requestId={}, strategyId={}, validForTracks: requested={}, actual={}",
                event.requestId(),
                strategy.id(),
                generated.validForTracks(),
                strategy.validForTracks()
        );
    }

}
