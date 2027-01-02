package com.coradio.rotation.application.dj;

import com.coradio.rotation.application.service.outbox.OutboxService;
import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.strategy.out.DjStrategyRequest;
import com.coradio.rotation.domain.port.in.dj.DjStrategyRequestUseCase;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DjStrategyRequestService implements DjStrategyRequestUseCase {

    @Value("${dj.strategy-request.type}")
    private String eventType;

    @Value("${dj.strategy-request.stream}")
    private String destination;

    @Value("${dj.strategy-request.max-retries}")
    private int maxRetries;

    private final DjRequestRepositoryPort djRequestRepository;
    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void requestStrategy(DjStrategyRequest request) {
        Instant now = Instant.now();

        Optional<DjRequest> activeRequest = djRequestRepository.findActiveStrategyRequest();

        if (activeRequest.isPresent()) {
            handleActiveRequest(activeRequest.get(), now);
            return;
        }

        createRequest(request, now);
    }

    private void handleActiveRequest(DjRequest activeRequest, Instant now) {
        if (activeRequest.status() != DjRequestStatus.RETRY_WAIT) {
            return;
        }

        if (activeRequest.retryAt() == null || activeRequest.retryAt().isAfter(now)) {
            return;
        }

        djRequestRepository
                .claimForRetry(activeRequest.requestId(), now)
                .ifPresent(this::enqueue);
    }

    private void createRequest(DjStrategyRequest request, Instant now) {
        DjRequest djRequest = new DjRequest(
                request.requestId(),
                DjRequestType.STRATEGY,
                DjRequestStatus.QUEUED,
                toPayload(request),
                now,
                now,
                null,
                null,
                null,
                null,
                null,
                0,
                maxRetries,
                null,
                null,
                null,
                null
        );

        djRequest = djRequestRepository.save(djRequest);
        enqueue(djRequest);
    }

    private void enqueue(DjRequest request) {
        try {
            DjStrategyRequest strategyRequest =
                    objectMapper.convertValue(
                            request.payload(),
                            DjStrategyRequest.class
                    );

            String payload = objectMapper.writeValueAsString(strategyRequest);
            UUID outboxEventId = UUID.randomUUID();

            int updated = djRequestRepository.updateOutboxEventId(
                    request.requestId(),
                    outboxEventId
            );

            if (updated == 0) {
                throw new IllegalStateException("Failed to associate outbox event with DJ strategy request");
            }

            outboxService.enqueue(
                    outboxEventId,
                    eventType,
                    destination,
                    payload
            );
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize DJ strategy request", exception);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toPayload(DjStrategyRequest request) {
        return objectMapper.convertValue(request, Map.class);
    }

}
