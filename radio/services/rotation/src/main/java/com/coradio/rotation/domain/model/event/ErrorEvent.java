package com.coradio.rotation.domain.model.event;

public record ErrorEvent(
        String errorMessage,
        boolean sendEmail
) {
}
