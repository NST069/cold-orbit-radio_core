package com.coradio.notification.infrastructure.exception;

import com.coradio.notification.domain.enums.EventType;

public class EventMappingException extends RuntimeException {
    public EventMappingException(EventType eventType, Throwable cause) {
        super("Event mapping failed. Event type: "+eventType.name(), cause);
    }
}
