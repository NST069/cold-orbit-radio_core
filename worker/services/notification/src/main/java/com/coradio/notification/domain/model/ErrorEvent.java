package com.coradio.notification.domain.model;

import jakarta.validation.constraints.NotBlank;

public record ErrorEvent(
        @NotBlank String errorMessage,
        boolean sendEmail
) {
}
