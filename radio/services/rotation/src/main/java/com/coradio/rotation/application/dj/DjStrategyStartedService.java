package com.coradio.rotation.application.dj;

import com.coradio.rotation.application.service.outbox.OutboxService;
import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.strategy.in.DjStrategyStartedEvent;
import com.coradio.rotation.domain.port.in.dj.DjStrategyStartedUseCase;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DjStrategyStartedService implements DjStrategyStartedUseCase {

    @Value("${dj.strategy-started.type}")
    private String eventType;

    @Value("${dj.strategy-started.stream}")
    private String destination;

    private final DjRequestRepositoryPort djRequestRepository;
    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void publish(DjStrategyStartedEvent event) {
        Instant now = Instant.now();

        DjRequest request = new DjRequest(
                event.requestId(),
                DjRequestType.POST,
                DjRequestStatus.QUEUED,
                toPayload(event),
                now,
                now,
                null,
                null,
                null,
                null,
                null,
                0,
                0,
                null,
                null,
                null,
                null
        );

        request = djRequestRepository.save(request);

        try {
            String payload = objectMapper.writeValueAsString(event);
            UUID outboxEventId = UUID.randomUUID();

            int updated = djRequestRepository.updateOutboxEventId(
                    request.requestId(),
                    outboxEventId
            );

            if (updated == 0) {
                throw new IllegalStateException("Failed to associate outbox event with DJ post request");
            }

            outboxService.enqueue(
                    outboxEventId,
                    eventType,
                    destination,
                    payload
            );
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize DJ strategy started event", exception);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toPayload(DjStrategyStartedEvent event) {
        return objectMapper.convertValue(event, Map.class);
    }

}
