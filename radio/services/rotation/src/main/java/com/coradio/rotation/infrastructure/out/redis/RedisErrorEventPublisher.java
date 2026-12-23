package com.coradio.rotation.infrastructure.out.redis;

import com.coradio.rotation.domain.enums.NotificationEvent;
import com.coradio.rotation.domain.model.event.ErrorEvent;
import com.coradio.rotation.domain.port.out.scrobbler.ErrorEventPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
@Slf4j
@RequiredArgsConstructor
public class RedisErrorEventPublisher implements ErrorEventPublisher {

    @Value("${notification.stream}")
    private String STREAM;

    private final RedisEventPublisher redisEventPublisher;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void publish(Instant createdAt, ErrorEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);

            redisEventPublisher.publishToStream(NotificationEvent.ERROR, STREAM, createdAt, null, payload);
        } catch (JsonProcessingException e) {
            log.error("Failed to publish error event", e);
        }
    }
}