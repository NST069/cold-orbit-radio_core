package com.coradio.rotation.infrastructure.in.redis;

public record RedisEventEnvelope(
        String eventId,
        String type,
        String payload,
        long createdAt,
        long expiresAt
) {
}
