package com.coradio.notification.domain.port.in;

import com.coradio.notification.domain.model.StreamEvent;

public interface ProcessIncomingEventUseCase {

    boolean route(StreamEvent event);
}
