package com.coradio.rotation.infrastructure.out.persistense.adapter;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.port.out.persistence.DjStrategyRepositoryPort;
import com.coradio.rotation.infrastructure.out.persistense.entity.DjStrategyEntity;
import com.coradio.rotation.infrastructure.out.persistense.mapper.DjStrategyMapper;
import com.coradio.rotation.infrastructure.out.persistense.repository.DjStrategyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class DjStrategyAdapter implements DjStrategyRepositoryPort {

    private final DjStrategyRepository repository;
    private final DjStrategyMapper mapper;

    @Override
    public DjStrategy save(DjStrategy strategy) {
        DjStrategyEntity entity = mapper.toEntity(strategy);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<DjStrategy> findLatest() {
        return repository.findFirstByOrderByCreatedAtDesc()
                .map(mapper::toDomain);
    }

    @Override
    public Optional<DjStrategy> findById(UUID id) {
        return repository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    public int consumeTracks(UUID strategyId, int count) {
        if (count <= 0) {
            return 0;
        }
        return repository.consumeTracks(strategyId, count);
    }

    @Override
    @Transactional
    public boolean markStarted(UUID strategyId, Instant startedAt) {
        return repository.markStarted(strategyId, startedAt) == 1;
    }
}
