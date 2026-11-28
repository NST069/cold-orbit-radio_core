package com.coradio.notification.domain.port.in;

import com.coradio.notification.domain.model.ErrorEvent;
import java.util.UUID;

public interface ProcessErrorEventUseCase {

    boolean handle(UUID eventId, ErrorEvent error);
}
