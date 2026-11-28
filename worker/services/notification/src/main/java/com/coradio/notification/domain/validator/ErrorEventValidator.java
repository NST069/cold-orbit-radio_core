package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class ErrorEventValidator implements IncomingEventValidator {

    private final ObjectMapper objectMapper;

    @Override
    public EventType supports() {
        return EventType.ERROR;
    }

    @Override
    public void validate(String payload) {
        try {
            ErrorEvent errorEvent = objectMapper.readValue(
                    payload,
                    ErrorEvent.class
            );

        } catch (Exception e) {
            throw new InvalidEventPayloadException(EventType.ERROR.name(), e);
        }
    }
}
