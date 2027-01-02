package com.coradio.rotation.infrastructure.out.persistense.adapter;

import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import com.coradio.rotation.infrastructure.out.persistense.mapper.DjRequestMapper;
import com.coradio.rotation.infrastructure.out.persistense.repository.DjRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DjRequestAdapter implements DjRequestRepositoryPort {

    private static final List<DjRequestStatus> ACTIVE_STATUSES = List.of(
            DjRequestStatus.QUEUED,
            DjRequestStatus.WAITING_RESPONSE,
            DjRequestStatus.RETRY_WAIT
    );

    private final DjRequestRepository repository;
    private final DjRequestMapper mapper;

    @Override
    public DjRequest save(DjRequest request) {
        return mapper.toDomain(
                repository.save(mapper.toEntity(request))
        );
    }

    @Override
    public Optional<DjRequest> findRequest(UUID requestId) {
        return repository.findById(requestId)
                .map(mapper::toDomain);
    }

    @Override
    public Optional<DjRequest> findActiveStrategyRequest() {
        return repository
                .findFirstByRequestTypeAndStatusInOrderByCreatedAtDesc(
                        DjRequestType.STRATEGY,
                        ACTIVE_STATUSES
                )
                .map(mapper::toDomain);
    }

    @Override
    public List<DjRequest> findRequestsReadyForRetry(
            DjRequestType requestType,
            Instant now,
            int limit
    ) {
        if (limit <= 0) {
            return List.of();
        }

        return repository
                .findByRequestTypeAndStatusAndRetryAtLessThanEqualOrderByRetryAtAsc(
                        requestType,
                        DjRequestStatus.RETRY_WAIT,
                        now,
                        PageRequest.ofSize(limit)
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<DjRequest> findRequestsWithExpiredResponseDeadline(
            DjRequestType requestType,
            Instant now,
            int limit
    ) {
        if (limit <= 0) {
            return List.of();
        }

        return repository
                .findByRequestTypeAndStatusAndResponseDeadlineAtLessThanEqualOrderByResponseDeadlineAtAsc(
                        requestType,
                        DjRequestStatus.WAITING_RESPONSE,
                        now,
                        PageRequest.ofSize(limit)
                )
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public Optional<DjRequest> claimForRetry(UUID requestId, Instant now) {
        int claimed = repository.claimDueRetry(
                requestId,
                DjRequestType.STRATEGY,
                DjRequestStatus.RETRY_WAIT,
                DjRequestStatus.QUEUED,
                now
        );

        if (claimed == 0) {
            return Optional.empty();
        }

        return repository.findById(requestId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional
    public int markAsWaitingForResponse(
            UUID outboxEventId,
            Instant sentAt,
            Instant responseDeadlineAt
    ) {
        return repository.markAsWaitingForResponse(
                outboxEventId,
                DjRequestStatus.QUEUED,
                DjRequestStatus.WAITING_RESPONSE,
                sentAt,
                responseDeadlineAt
        );
    }

    @Override
    @Transactional
    public int updateOutboxEventId(
            UUID requestId,
            UUID outboxEventId
    ) {
        return repository.updateOutboxEventId(
                requestId,
                outboxEventId,
                DjRequestStatus.QUEUED,
                Instant.now()
        );
    }

    @Override
    @Transactional
    public int completeRequest(
            UUID requestId,
            DjRequestType requestType,
            List<DjRequestStatus> expectedStatuses,
            DjRequestStatus targetStatus,
            String errorType,
            String errorCode,
            String errorMessage,
            Instant completedAt
    ) {
        return repository.completeRequest(
                requestId,
                requestType,
                expectedStatuses,
                targetStatus,
                errorType,
                errorCode,
                errorMessage,
                completedAt
        );
    }

    @Override
    public int scheduleRetry(
            UUID requestId,
            DjRequestType requestType,
            List<DjRequestStatus> expectedStatuses,
            Instant retryAt,
            String errorType,
            String errorCode,
            String errorMessage,
            Instant updatedAt
    ) {
        return repository.scheduleRetry(
                requestId,
                requestType,
                expectedStatuses,
                DjRequestStatus.RETRY_WAIT,
                retryAt,
                errorType,
                errorCode,
                errorMessage,
                updatedAt
        );
    }

}
