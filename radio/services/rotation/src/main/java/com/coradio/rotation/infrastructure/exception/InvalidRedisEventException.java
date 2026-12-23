package com.coradio.rotation.infrastructure.exception;

public class InvalidRedisEventException extends RuntimeException {

    public InvalidRedisEventException(String message) {
        super(message);
    }

    public InvalidRedisEventException(String message, Throwable cause) {
        super(message, cause);
    }
}
