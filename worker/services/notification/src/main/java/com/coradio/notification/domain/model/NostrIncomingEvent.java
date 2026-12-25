package com.coradio.notification.domain.model;

import java.util.UUID;

public record NostrIncomingEvent(
        UUID requestId,
        NostrEvent post
) {

}
