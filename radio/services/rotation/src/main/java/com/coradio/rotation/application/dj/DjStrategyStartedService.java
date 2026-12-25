package com.coradio.rotation.application.dj;

import com.coradio.rotation.application.service.outbox.OutboxService;
import com.coradio.rotation.domain.model.strategy.in.DjStrategyStartedEvent;
import com.coradio.rotation.domain.port.in.dj.DjStrategyStartedUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class DjStrategyStartedService implements DjStrategyStartedUseCase {

    @Value("${dj.strategy-started.type}")
    private String EVENT_TYPE;

    @Value("${dj.strategy-started.stream}")
    private String DESTINATION;

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(DjStrategyStartedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);

            outboxService.enqueue(
                    event.eventId(),
                    EVENT_TYPE,
                    DESTINATION,
                    payload
            );
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Failed to serialize DJ strategy started event",
                    exception
            );
        }
    }
}
