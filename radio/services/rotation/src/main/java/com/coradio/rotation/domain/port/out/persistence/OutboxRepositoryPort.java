package com.coradio.rotation.domain.port.out.persistence;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxRepositoryPort {

    OutboxEvent save(OutboxEvent event);

    List<OutboxEvent> findUnpublished(int limit);

    void markPublished(UUID id, Instant publishedAt);
}
