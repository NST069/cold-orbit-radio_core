package com.coradio.notification.infrastructure.out.messaging.nostr;

import java.util.List;
import java.util.Map;

public record NostrPublishResult(
        String eventId,
        List<String> acceptingRelays,
        Map<String, String> failures
) {
    public boolean accepted() {
        return !acceptingRelays.isEmpty();
    }
}
