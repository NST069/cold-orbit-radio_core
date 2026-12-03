package com.coradio.rotation.domain.model;

public record ErrorEvent(
        String errorMessage,
        boolean sendEmail
) {
}
