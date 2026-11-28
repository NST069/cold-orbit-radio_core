package com.coradio.notification.infrastructure.exception;

public class InvalidEventPayloadException extends RuntimeException {
    public InvalidEventPayloadException(String message, Throwable source) {
        super(message);
    }
}
