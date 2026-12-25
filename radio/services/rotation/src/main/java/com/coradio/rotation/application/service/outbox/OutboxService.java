package com.coradio.rotation.application.service.outbox;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.domain.port.in.OutboxUseCase;
import com.coradio.rotation.domain.port.out.persistence.OutboxRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxService implements OutboxUseCase {

    private final OutboxRepositoryPort outboxRepository;

    @Transactional
    public OutboxEvent enqueue(
            UUID eventId,
            String eventType,
            String destination,
            String payload
    ) {
        Instant now = Instant.now();

        OutboxEvent event = new OutboxEvent(
                null,
                eventId,
                eventType,
                destination,
                payload,
                null,
                null,
                now,
                null
        );

        return outboxRepository.save(event);
    }

    @Transactional
    public OutboxEvent enqueue(
            UUID eventId,
            String eventType,
            String destination,
            String payload,
            Instant eventCreatedAt,
            Instant eventExpiredAt
    ) {
        OutboxEvent event = new OutboxEvent(
                null,
                eventId,
                eventType,
                destination,
                payload,
                eventCreatedAt.getEpochSecond(),
                eventExpiredAt != null ? eventExpiredAt.getEpochSecond() : -1L,
                Instant.now(),
                null
        );

        return outboxRepository.save(event);
    }
}
