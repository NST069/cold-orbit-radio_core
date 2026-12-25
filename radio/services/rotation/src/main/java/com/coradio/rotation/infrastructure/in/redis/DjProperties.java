package com.coradio.rotation.infrastructure.in.redis;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "dj")
public record DjProperties(
        StrategyRequest strategyRequest,
        StrategyResponse strategyResponse
) {
    public record StrategyRequest(
            String stream,
            String type
    ) {
    }

    public record StrategyResponse(
            String stream,
            String type,
            String consumerGroup,
            String consumerName,
            int batchSize,
            Duration pollTimeout,
            Duration retryDelay
    ) {
    }
}
