package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.in.DjStrategyGeneratedEvent;
import com.coradio.rotation.domain.model.strategy.in.GeneratedDjStrategy;
import com.coradio.rotation.domain.port.in.DjStrategyGeneratedHandlerPort;
import com.coradio.rotation.domain.port.out.persistence.DjStrategyRepositoryPort;
import com.coradio.rotation.domain.port.out.persistence.TrackCatalogPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DjStrategyGeneratedHandler implements DjStrategyGeneratedHandlerPort {

    private final DjStrategyRepositoryPort djStrategyRepository;
    private final DjStrategyGeneratedMapper mapper;
    private final TrackCatalogPort trackCatalog;
    private final DjStrategyMatchingFilters filters;

    @Transactional
    public void handle(DjStrategyGeneratedEvent event) {
        GeneratedDjStrategy generated = event.strategy();

        if (generated.validForTracks() <= 0) {
            throw new IllegalArgumentException("DJ strategy validForTracks must be positive");
        }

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

        int actualValidForTracks = (int) Math.min(
                generated.validForTracks(),
                found
        );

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
