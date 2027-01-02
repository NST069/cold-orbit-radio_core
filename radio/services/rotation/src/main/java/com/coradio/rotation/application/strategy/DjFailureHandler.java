package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.model.event.DjFailureEvent;
import com.coradio.rotation.domain.port.in.DjFailureHandlerPort;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DjFailureHandler implements DjFailureHandlerPort {

    private final DjRequestRepositoryPort djRequestRepository;
    private final DjFailurePolicy failurePolicy;

    @Value("${dj.retry-delay}")
    private Duration retryDelay;

    private static final List<DjRequestStatus> ACCEPTED_STATUSES = List.of(
            DjRequestStatus.QUEUED,
            DjRequestStatus.WAITING_RESPONSE
    );

    @Transactional
    @Override
    public void handle(DjFailureEvent event, DjRequestType requestType) {
        Instant now = Instant.now();

        Optional<DjRequest> optionalRequest = djRequestRepository.findRequest(event.requestId());

        if (optionalRequest.isEmpty()) {
            log.warn("DJ failure ignored: requestId={}, request not found", event.requestId());
            return;
        }

        DjRequest request = optionalRequest.get();

        if (request.requestType() != requestType || !ACCEPTED_STATUSES.contains(request.status())) {
            log.warn(
                    "DJ failure ignored: requestId={}, requestType={}, status={}",
                    event.requestId(),
                    request.requestType(),
                    request.status()
            );
            return;
        }

        DjFailurePolicy.FailureDecision decision = failurePolicy.evaluate(event, request, now, retryDelay);

        int updated;

        if (decision.retryable()) {
            updated = djRequestRepository.scheduleRetry(
                    event.requestId(),
                    requestType,
                    ACCEPTED_STATUSES,
                    decision.retryAt(),
                    event.error().type(),
                    event.error().code(),
                    event.error().message(),
                    now
            );
        } else {
            updated = djRequestRepository.completeRequest(
                    event.requestId(),
                    requestType,
                    ACCEPTED_STATUSES,
                    DjRequestStatus.FAILED,
                    event.error().type(),
                    event.error().code(),
                    event.error().message(),
                    now
            );
        }

        if (updated == 0) {
            log.warn("DJ failure ignored: requestId={}, concurrent state change", event.requestId());
            return;
        }

        log.warn(
                "DJ request failed: requestId={}, requestType={}, retryable={}, targetStatus={}, retryAt={}, errorType={}, errorCode={}",
                event.requestId(),
                requestType,
                decision.retryable(),
                decision.targetStatus(),
                decision.retryAt(),
                event.error().type(),
                event.error().code()
        );
    }

}
