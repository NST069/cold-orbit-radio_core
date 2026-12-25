package com.coradio.rotation.application.dj;

import com.coradio.rotation.application.service.outbox.OutboxService;
import com.coradio.rotation.domain.model.strategy.out.DjStrategyRequest;
import com.coradio.rotation.domain.port.in.dj.DjStrategyRequestUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class DjStrategyRequestService implements DjStrategyRequestUseCase {

    @Value("${dj.strategy-request.type}")
    private String EVENT_TYPE;

    @Value("${dj.strategy-request.stream}")
    private String DESTINATION;

    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    @Override
    public void requestStrategy(DjStrategyRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);

            outboxService.enqueue(
                    request.requestId(),
                    EVENT_TYPE,
                    DESTINATION,
                    payload
            );
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                    "Failed to serialize DJ strategy request",
                    exception
            );
        }
    }
}
