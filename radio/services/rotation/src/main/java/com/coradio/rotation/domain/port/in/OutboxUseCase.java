package com.coradio.rotation.domain.port.in;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import java.util.UUID;

public interface OutboxUseCase {

    OutboxEvent enqueue(
            UUID eventId,
            String eventType,
            String destination,
            String payload
    );
}
