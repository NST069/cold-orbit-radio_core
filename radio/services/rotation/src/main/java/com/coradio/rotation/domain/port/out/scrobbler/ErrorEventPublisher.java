package com.coradio.rotation.domain.port.out.scrobbler;

import com.coradio.rotation.domain.model.ErrorEvent;
import java.time.Instant;

public interface ErrorEventPublisher {

    void publish(Instant createdAt, ErrorEvent event);
}
