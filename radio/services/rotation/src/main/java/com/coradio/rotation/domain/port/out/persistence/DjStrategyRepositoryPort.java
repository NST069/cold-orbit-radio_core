package com.coradio.rotation.domain.port.out.persistence;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface DjStrategyRepositoryPort {

    DjStrategy save(DjStrategy strategy);

    Optional<DjStrategy> findLatest();

    Optional<DjStrategy> findById(UUID id);

    int consumeTracks(UUID strategyId, int count);

    boolean markStarted(UUID strategyId, Instant startedAt);
}
