package com.coradio.rotation.domain.model.event;

import java.util.UUID;

public record DjFailureEvent(
        UUID requestId,
        DjFailure error,
        Long retryAt
) {
}
