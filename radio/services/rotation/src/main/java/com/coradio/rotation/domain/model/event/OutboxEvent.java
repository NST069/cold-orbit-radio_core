package com.coradio.rotation.domain.model.event;

import java.time.Instant;
import java.util.UUID;

public record OutboxEvent(
        UUID id,
        UUID eventId,
        String eventType,
        String destination,
        String payload,
        Long eventCreatedAt,
        Long eventExpiresAt,
        Instant createdAt,
        Instant publishedAt
) {
}
