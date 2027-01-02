package com.coradio.rotation.application.service.outbox;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.domain.port.out.persistence.OutboxRepositoryPort;
import com.coradio.rotation.domain.port.out.redis.OutboxEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisherService {

    private static final int BATCH_SIZE = 50;

    private final OutboxRepositoryPort outboxRepository;
    private final OutboxEventPublisher eventPublisher;
    private final OutboxPublicationService publicationService;

    @Scheduled(fixedDelayString = "${rotation.outbox.publish-interval:1000}")
    public void publishPendingEvents() {
        List<OutboxEvent> events =
                outboxRepository.findUnpublished(BATCH_SIZE);

        for (OutboxEvent event : events) {
            try {
                eventPublisher.publish(event);
                publicationService.markPublished(event);

                log.debug("Published outbox event {}", event.eventId());
            } catch (Exception exception) {
                log.error(
                        "Failed to publish outbox event {}",
                        event.eventId(),
                        exception
                );
            }
        }
    }
}
