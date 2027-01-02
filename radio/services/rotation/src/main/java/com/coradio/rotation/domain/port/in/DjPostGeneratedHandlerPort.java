package com.coradio.rotation.domain.port.in;

import com.coradio.rotation.domain.model.event.DjPostGeneratedEvent;

public interface DjPostGeneratedHandlerPort {

    void handle(DjPostGeneratedEvent event);
}
