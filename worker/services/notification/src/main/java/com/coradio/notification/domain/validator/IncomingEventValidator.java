package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;

public interface IncomingEventValidator {

    EventType supports();

    void validate(String payload);
}
