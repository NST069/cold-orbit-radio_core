package com.coradio.rotation.infrastructure.out.persistense.mapper;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.infrastructure.out.persistense.entity.DjStrategyEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DjStrategyMapper {

    public DjStrategyEntity toEntity(DjStrategy strategy) {
        return DjStrategyEntity.builder()
                .id(strategy.id())
                .name(strategy.name())
                .description(strategy.description())
                .mood(strategy.mood())
                .validForTracks(strategy.validForTracks())
                .tracksRemaining(strategy.tracksRemaining())
                .filters(strategy.filters())
                .startedAt(strategy.startedAt())
                .createdAt(strategy.createdAt())
                .build();
    }

    public DjStrategy toDomain(DjStrategyEntity entity) {
        return new DjStrategy(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getMood(),
                entity.getValidForTracks(),
                entity.getTracksRemaining(),
                entity.getFilters(),
                entity.getStartedAt(),
                entity.getCreatedAt()
        );
    }
}
