package com.coradio.rotation.infrastructure.in.redis;

import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.event.DjFailureEvent;
import com.coradio.rotation.domain.port.in.DjFailureHandlerPort;
import com.coradio.rotation.infrastructure.exception.InvalidRedisEventException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class DjStrategyFailedEventHandler implements RedisEventHandler {

    private final DjProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DjFailureHandlerPort service;

    @Override
    public String eventType() {
        return properties.strategyResponse().failedType();
    }

    @Override
    public void handle(RedisEventEnvelope envelope) {
        DjFailureEvent event;

        try {
            event = objectMapper.readValue(
                    envelope.payload(),
                    DjFailureEvent.class
            );
        } catch (JsonProcessingException | IllegalArgumentException e) {
            log.error("Mapping error: {}", e.getMessage());
            throw new InvalidRedisEventException("Invalid DJ strategy failure payload", e);
        }

        validate(event);

        log.debug("DJ Strategy Failed Event: {}", event);

        service.handle(event, DjRequestType.STRATEGY);
    }

    private void validate(DjFailureEvent event) {
        if (event == null || event.requestId() == null) {
            throw new InvalidRedisEventException("Missing DJ strategy failure requestId");
        }

        if (event.error() == null) {
            throw new InvalidRedisEventException("Missing DJ strategy failure error");
        }

        if (event.error().type() == null || event.error().type().isBlank()) {
            throw new InvalidRedisEventException("Missing DJ strategy failure error type");
        }

        if (event.error().code() == null || event.error().code().isBlank()) {
            throw new InvalidRedisEventException("Missing DJ strategy failure error code");
        }

        if (event.error().message() == null || event.error().message().isBlank()) {
            throw new InvalidRedisEventException("Missing DJ strategy failure error message");
        }
    }
}
