package com.coradio.rotation.domain.model.event;

import java.util.UUID;

public record DjPostGeneratedEvent(
        UUID requestId,
        String status
) {
}
