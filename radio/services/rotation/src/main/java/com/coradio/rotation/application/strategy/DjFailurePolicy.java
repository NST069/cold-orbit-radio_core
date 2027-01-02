package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.model.event.DjFailureEvent;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.time.Instant;

@Component
public class DjFailurePolicy {

    public FailureDecision evaluate(
            DjFailureEvent event,
            DjRequest request,
            Instant now,
            Duration retryDelay
    ) {
        boolean retryable = switch (event.error().type()) {
            case "RATE_LIMIT",
                 "PROVIDER_ERROR",
                 "GENERATION_ERROR" -> true;
            case "GENERATION_DISABLED" -> false;
            default -> false;
        };

        if (!retryable || request.retryCount() >= request.maxRetries()) {
            return new FailureDecision(false, DjRequestStatus.FAILED, null);
        }

        Instant retryAt = event.retryAt() != null
                ? Instant.ofEpochMilli(event.retryAt())
                : now.plus(retryDelay);

        return new FailureDecision(true, DjRequestStatus.RETRY_WAIT, retryAt);
    }

    public record FailureDecision(
            boolean retryable,
            DjRequestStatus targetStatus,
            Instant retryAt
    ) {
    }

}
