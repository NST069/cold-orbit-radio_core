package com.coradio.notification.infrastructure.out.messaging.nostr;

import java.util.List;

public record NostrRelayConfig(
        List<String> relays
) {
}
