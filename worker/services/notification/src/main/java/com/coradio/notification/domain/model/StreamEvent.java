package com.coradio.notification.domain.model;

import com.coradio.notification.domain.enums.EventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StreamEvent(
        @NotNull UUID eventId,
        EventType eventType,
        @NotBlank String payload,
        @NotNull long createdAt,
        @NotNull long expiresAt
) {
}
