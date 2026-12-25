package com.coradio.notification.infrastructure.out.messaging.nostr;

public record RelayOutcome(
        String relay,
        boolean accepted,
        String reason
) {
    static RelayOutcome success(String relay) {
        return new RelayOutcome(relay, true, null);
    }

    static RelayOutcome failure(String relay, String reason) {
        return new RelayOutcome(relay, false, reason);
    }
}
