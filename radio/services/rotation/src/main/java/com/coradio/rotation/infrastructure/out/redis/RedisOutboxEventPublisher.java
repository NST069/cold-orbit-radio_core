package com.coradio.rotation.infrastructure.out.redis;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.domain.port.out.redis.OutboxEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class RedisOutboxEventPublisher implements OutboxEventPublisher {

    private final StringRedisTemplate redisTemplate;

    @Override
    public void publish(OutboxEvent event) {
        Map<String, String> fields = Map.of(
                "eventId", event.eventId().toString(),
                "type", event.eventType(),
                "payload", event.payload(),
                "createdAt", event.eventCreatedAt() != null ? String.valueOf(event.eventCreatedAt()) : String.valueOf(event.createdAt().getEpochSecond()),
                "expiresAt", event.eventExpiresAt() != null ? String.valueOf(event.eventExpiresAt()) : "-1"
        );

        redisTemplate.opsForStream().add(event.destination(), fields);
    }
}
