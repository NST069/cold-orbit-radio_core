package com.coradio.rotation.infrastructure.in.redis;

import com.coradio.rotation.domain.model.event.DjPostGeneratedEvent;
import com.coradio.rotation.domain.port.in.DjPostGeneratedHandlerPort;
import com.coradio.rotation.infrastructure.exception.InvalidRedisEventException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class DjPostGeneratedEventHandler implements RedisEventHandler {

    private final DjProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DjPostGeneratedHandlerPort service;

    @Override
    public String eventType() {
        return properties.postResponse().type();
    }

    @Override
    public void handle(RedisEventEnvelope envelope) {
        DjPostGeneratedEvent event;

        try {
            event = objectMapper.readValue(
                    envelope.payload(),
                    DjPostGeneratedEvent.class
            );
        } catch (JsonProcessingException | IllegalArgumentException e) {
            log.error("Mapping error: {}", e.getMessage());
            throw new InvalidRedisEventException("Invalid DJ post generated payload", e);
        }

        validate(event);

        log.debug("DJ Post Generated Event: {}", event);

        service.handle(event);
    }

    private void validate(DjPostGeneratedEvent event) {
        if (event == null || event.requestId() == null) {
            throw new InvalidRedisEventException("Missing DJ post requestId");
        }

        if (!"ok".equals(event.status())) {
            throw new InvalidRedisEventException("Invalid DJ post status");
        }
    }
}
