package com.coradio.rotation.infrastructure.out.persistense.adapter;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.domain.port.out.persistence.OutboxRepositoryPort;
import com.coradio.rotation.infrastructure.out.persistense.entity.OutboxEntity;
import com.coradio.rotation.infrastructure.out.persistense.mapper.OutboxMapper;
import com.coradio.rotation.infrastructure.out.persistense.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class OutboxAdapter implements OutboxRepositoryPort {

    private final OutboxRepository repository;
    private final OutboxMapper mapper;

    @Override
    @Transactional
    public OutboxEvent save(OutboxEvent event) {
        OutboxEntity entity = mapper.toEntity(event);
        OutboxEntity saved = repository.save(entity);

        return mapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutboxEvent> findUnpublished(int limit) {
        if (limit <= 0) {
            return List.of();
        }

        return repository
                .findByPublishedAtIsNullOrderByCreatedAtAsc(
                        PageRequest.of(0, limit)
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public int markPublished(UUID id, Instant publishedAt) {
        return repository.markPublished(id, publishedAt);
    }
}
