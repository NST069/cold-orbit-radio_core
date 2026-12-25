package com.coradio.notification.domain.port.in;

import com.coradio.notification.domain.model.NostrEvent;
import java.util.UUID;

public interface PublishNostrEventUseCase {

    boolean publish(UUID eventId, NostrEvent event, long expiresAt);
}
