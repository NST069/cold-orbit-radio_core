package com.coradio.rotation.domain.port.out.redis;

import com.coradio.rotation.domain.model.event.OutboxEvent;

public interface OutboxEventPublisher {

    void publish(OutboxEvent event);
}
