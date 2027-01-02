package com.coradio.rotation.domain.port.out.persistence;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.enums.DjRequestType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DjRequestRepositoryPort {

    DjRequest save(DjRequest request);

    Optional<DjRequest> findRequest(UUID requestId);

    Optional<DjRequest> findActiveStrategyRequest();

    List<DjRequest> findRequestsReadyForRetry(
            DjRequestType requestType,
            Instant now,
            int limit
    );

    List<DjRequest> findRequestsWithExpiredResponseDeadline(
            DjRequestType requestType,
            Instant now,
            int limit
    );

    Optional<DjRequest> claimForRetry(UUID requestId, Instant now);

    int markAsWaitingForResponse(
            UUID outboxEventId,
            Instant sentAt,
            Instant responseDeadlineAt
    );

    int updateOutboxEventId(
            UUID requestId,
            UUID outboxEventId
    );

    int completeRequest(
            UUID requestId,
            DjRequestType requestType,
            List<DjRequestStatus> expectedStatuses,
            DjRequestStatus targetStatus,
            String errorType,
            String errorCode,
            String errorMessage,
            Instant completedAt
    );

    int scheduleRetry(
            UUID requestId,
            DjRequestType requestType,
            List<DjRequestStatus> expectedStatuses,
            Instant retryAt,
            String errorType,
            String errorCode,
            String errorMessage,
            Instant updatedAt
    );
}
