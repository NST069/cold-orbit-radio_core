package com.coradio.notification.infrastructure.out.messaging.nostr;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.nio.file.Path;

@ConfigurationProperties(prefix = "nostr")
public record NostrProperties(
        Path privateKeyPath,
        Path relaysPath
) {
}
