package com.coradio.rotation.domain.port.in;

import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.event.DjFailureEvent;

public interface DjFailureHandlerPort {

    void handle(DjFailureEvent event, DjRequestType requestType);
}
