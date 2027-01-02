package com.coradio.rotation.application.service.outbox;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import com.coradio.rotation.domain.port.out.persistence.OutboxRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OutboxPublicationService {

    @Value("${dj.response-timeout:30s}")
    private Duration responseTimeout;

    @Value("${dj.strategy-request.type}")
    private String strategyRequestType;
    @Value("${dj.strategy-started.type}")
    private String strategyStartedType;

    private final OutboxRepositoryPort outboxRepository;
    private final DjRequestRepositoryPort djRequestRepository;

    @Transactional
    public void markPublished(OutboxEvent event) {
        Instant publishedAt = Instant.now();

        outboxRepository.markPublished(
                event.id(),
                publishedAt
        );

        if (isDjEvent(event)) {
            djRequestRepository.markAsWaitingForResponse(
                    event.eventId(),
                    publishedAt,
                    publishedAt.plus(responseTimeout)
            );
        }
    }

    private boolean isDjEvent(      OutboxEvent event ) {
        return Set.of(
                strategyRequestType,
                strategyStartedType
        ).contains(event.eventType());
    }
}
