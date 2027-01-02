package com.coradio.rotation.infrastructure.out.persistense.repository;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.infrastructure.out.persistense.entity.DjRequestEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DjRequestRepository extends JpaRepository<DjRequestEntity, UUID> {

    Optional<DjRequestEntity> findFirstByRequestTypeAndStatusInOrderByCreatedAtDesc(
            DjRequestType requestType,
            List<DjRequestStatus> statuses
    );

    List<DjRequestEntity> findByRequestTypeAndStatusAndRetryAtLessThanEqualOrderByRetryAtAsc(
            DjRequestType requestType,
            DjRequestStatus status,
            Instant now,
            Pageable pageable
    );

    List<DjRequestEntity> findByRequestTypeAndStatusAndResponseDeadlineAtLessThanEqualOrderByResponseDeadlineAtAsc(
            DjRequestType requestType,
            DjRequestStatus status,
            Instant now,
            Pageable pageable
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DjRequestEntity request
        SET request.status = :queuedStatus,
            request.retryCount = request.retryCount + 1,
            request.retryAt = null,
            request.updatedAt = :now
        WHERE request.requestId = :requestId
          AND request.requestType = :requestType
          AND request.status = :retryStatus
          AND request.retryAt <= :now
          AND request.retryCount < request.maxRetries
        """)
    int claimDueRetry(
            UUID requestId,
            DjRequestType requestType,
            DjRequestStatus retryStatus,
            DjRequestStatus queuedStatus,
            Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DjRequestEntity request
        SET request.status = :waitingStatus,
            request.lastSentAt = :sentAt,
            request.responseDeadlineAt = :responseDeadlineAt,
            request.updatedAt = :sentAt
        WHERE request.outboxEventId = :outboxEventId
          AND request.status = :queuedStatus
        """)
    int markAsWaitingForResponse(
            UUID outboxEventId,
            DjRequestStatus queuedStatus,
            DjRequestStatus waitingStatus,
            Instant sentAt,
            Instant responseDeadlineAt
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DjRequestEntity request
        SET request.outboxEventId = :outboxEventId,
            request.updatedAt = :now
        WHERE request.requestId = :requestId
          AND request.status = :queuedStatus
        """)
    int updateOutboxEventId(
            UUID requestId,
            UUID outboxEventId,
            DjRequestStatus queuedStatus,
            Instant now
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DjRequestEntity request
        SET request.status = :targetStatus,
            request.lastErrorType = :errorType,
            request.lastErrorCode = :errorCode,
            request.lastErrorMessage = :errorMessage,
            request.completedAt = :completedAt,
            request.updatedAt = :completedAt
        WHERE request.requestId = :requestId
          AND request.requestType = :requestType
          AND request.status IN :expectedStatuses
        """)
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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE DjRequestEntity request
        SET request.status = :retryStatus,
            request.retryAt = :retryAt,
            request.lastErrorType = :errorType,
            request.lastErrorCode = :errorCode,
            request.lastErrorMessage = :errorMessage,
            request.completedAt = null,
            request.updatedAt = :updatedAt
        WHERE request.requestId = :requestId
          AND request.requestType = :requestType
          AND request.status IN :expectedStatuses
          AND request.retryCount < request.maxRetries
        """)
    int scheduleRetry(
            UUID requestId,
            DjRequestType requestType,
            List<DjRequestStatus> expectedStatuses,
            DjRequestStatus retryStatus,
            Instant retryAt,
            String errorType,
            String errorCode,
            String errorMessage,
            Instant updatedAt
    );

}
