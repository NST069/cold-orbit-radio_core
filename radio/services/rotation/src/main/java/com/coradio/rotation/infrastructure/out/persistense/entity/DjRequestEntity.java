package com.coradio.rotation.infrastructure.out.persistense.entity;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "dj_request")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DjRequestEntity {

    @Id
    @Column(name = "request_id", nullable = false, updatable = false)
    private UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 16)
    private DjRequestType requestType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private DjRequestStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> payload;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "outbox_event_id")
    private UUID outboxEventId;

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    @Column(name = "retry_at")
    private Instant retryAt;

    @Column(name = "response_deadline_at")
    private Instant responseDeadlineAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "max_retries", nullable = false)
    private Integer maxRetries;

    @Column(name = "last_error_type", length = 64)
    private String lastErrorType;

    @Column(name = "last_error_code", length = 128)
    private String lastErrorCode;

    @Column(name = "last_error_message", columnDefinition = "TEXT")
    private String lastErrorMessage;

    @Column(name = "completed_at")
    private Instant completedAt;

}
