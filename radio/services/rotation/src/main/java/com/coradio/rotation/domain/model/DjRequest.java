package com.coradio.rotation.domain.model;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record DjRequest(
        UUID requestId,
        DjRequestType requestType,
        DjRequestStatus status,
        Map<String, Object> payload,
        Instant createdAt,
        Instant updatedAt,
        UUID outboxEventId,
        Instant lastSentAt,
        Instant retryAt,
        Instant responseDeadlineAt,
        Instant expiresAt,
        int retryCount,
        int maxRetries,
        String lastErrorType,
        String lastErrorCode,
        String lastErrorMessage,
        Instant completedAt
){
}
