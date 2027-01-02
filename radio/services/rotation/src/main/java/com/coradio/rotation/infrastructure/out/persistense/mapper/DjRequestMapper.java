package com.coradio.rotation.infrastructure.out.persistense.mapper;

import com.coradio.rotation.domain.model.DjRequest;
import com.coradio.rotation.infrastructure.out.persistense.entity.DjRequestEntity;
import org.springframework.stereotype.Component;

@Component
public class DjRequestMapper {

    public DjRequestEntity toEntity(DjRequest request) {
        return DjRequestEntity.builder()
                .requestId(request.requestId())
                .requestType(request.requestType())
                .status(request.status())
                .payload(request.payload())
                .createdAt(request.createdAt())
                .updatedAt(request.updatedAt())
                .outboxEventId(request.outboxEventId())
                .lastSentAt(request.lastSentAt())
                .retryAt(request.retryAt())
                .responseDeadlineAt(request.responseDeadlineAt())
                .expiresAt(request.expiresAt())
                .retryCount(request.retryCount())
                .maxRetries(request.maxRetries())
                .lastErrorType(request.lastErrorType())
                .lastErrorCode(request.lastErrorCode())
                .lastErrorMessage(request.lastErrorMessage())
                .completedAt(request.completedAt())
                .build();
    }

    public DjRequest toDomain(DjRequestEntity entity) {
        return new DjRequest(
                entity.getRequestId(),
                entity.getRequestType(),
                entity.getStatus(),
                entity.getPayload(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getOutboxEventId(),
                entity.getLastSentAt(),
                entity.getRetryAt(),
                entity.getResponseDeadlineAt(),
                entity.getExpiresAt(),
                entity.getRetryCount(),
                entity.getMaxRetries(),
                entity.getLastErrorType(),
                entity.getLastErrorCode(),
                entity.getLastErrorMessage(),
                entity.getCompletedAt()
        );
    }
}
