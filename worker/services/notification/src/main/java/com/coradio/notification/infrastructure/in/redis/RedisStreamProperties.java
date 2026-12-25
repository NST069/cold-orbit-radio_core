package com.coradio.notification.infrastructure.in.redis;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.time.Duration;

@ConfigurationProperties(prefix = "notification.redis")
public record RedisStreamProperties(
        Streams streams,
        String consumerGroup,
        String consumerName,
        int batchSize,
        Duration pollTimeout
) {
    public record Streams(
            String incoming,
            String scrobble,
            String errors,
            String nostr
    ) {
    }
}
