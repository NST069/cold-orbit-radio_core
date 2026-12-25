package com.coradio.notification.infrastructure.out.messaging.nostr;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.List;

@Component
@RequiredArgsConstructor
public class NostrRelayConfigProvider {

    private final NostrProperties properties;
    private final ObjectMapper objectMapper;

    public List<String> getRelays() {
        try {
            NostrRelayConfig config = objectMapper.readValue(
                    properties.relaysPath().toFile(),
                    NostrRelayConfig.class
            );

            if (config.relays() == null || config.relays().isEmpty()) {
                throw new IllegalStateException("Nostr relay list is empty");
            }

            return config.relays().stream()
                    .map(String::trim)
                    .peek(this::validateRelay)
                    .distinct()
                    .toList();

        } catch (Exception e) {
            throw new IllegalStateException("Failed to load Nostr relay configuration", e);
        }
    }

    private void validateRelay(String relay) {
        try {
            URI uri = URI.create(relay);

            if (!"wss".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getPath() != null && !uri.getPath().isEmpty()) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid Nostr relay URL: " + relay, e);
        }
    }
}
