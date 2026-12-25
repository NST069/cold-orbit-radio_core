package com.coradio.rotation.infrastructure.in.redis;

import com.coradio.rotation.domain.model.strategy.in.DjStrategyGeneratedEvent;
import com.coradio.rotation.domain.port.in.DjStrategyGeneratedHandlerPort;
import com.coradio.rotation.infrastructure.exception.InvalidRedisEventException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class DjStrategyGeneratedEventHandler implements RedisEventHandler {

    private final DjProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DjStrategyGeneratedHandlerPort service;

    @Override
    public String eventType() {
        return properties.strategyResponse().type();
    }

    @Override
    public void handle(RedisEventEnvelope envelope) {
        DjStrategyGeneratedEvent event;

        try {
            event = objectMapper.readValue(
                    envelope.payload(),
                    DjStrategyGeneratedEvent.class
            );
        } catch (JsonProcessingException | IllegalArgumentException e) {
            log.error("Mapping error: {}", e.getMessage());
            throw new InvalidRedisEventException("Invalid DJ strategy payload", e);
        }

        validate(event);

        log.debug("Dj Strategy Generated Event: {}", event);

        service.handle(event);
    }

    private void validate(DjStrategyGeneratedEvent event) {
        if (event == null || event.requestId() == null) {
            throw new InvalidRedisEventException("Missing DJ strategy requestId");
        }

        if (event.strategy() == null) {
            throw new InvalidRedisEventException("Missing generated strategy");
        }

        if (event.strategy().strategyId() == null) {
            throw new InvalidRedisEventException("Missing strategyId");
        }

        if (event.strategy().validForTracks() <= 0) {
            throw new InvalidRedisEventException("Invalid validForTracks");
        }
    }
}
