package com.coradio.notification.infrastructure.in.redis;

import com.coradio.notification.infrastructure.in.redis.incoming.IncomingStreamConsumer;
import com.coradio.notification.infrastructure.in.redis.scrobble.ScrobbleStreamConsumer;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class RedisStreamSubscriptionConfig {

    private final RedisStreamListener listener;
    private final RedisStreamProperties properties;
    private final IncomingStreamConsumer incomingStreamConsumer;
    private final ScrobbleStreamConsumer scrobbleStreamConsumer;
    private final RedisStreamHandler errorsStreamConsumer;

    @Bean
    ApplicationRunner subscribeToIncomingStreams() {
        return args -> {
            listener.listen(
                    properties.streams().incoming(),
                    properties.consumerGroup(),
                    properties.consumerName(),
                    incomingStreamConsumer
            );

            listener.start();
        };
    }

    @Bean
    ApplicationRunner subscribeToScrobbleStreams() {
        return args -> {
            listener.listen(
                    properties.streams().scrobble(),
                    properties.consumerGroup(),
                    properties.consumerName(),
                    scrobbleStreamConsumer
            );

            listener.start();
        };
    }

    @Bean
    ApplicationRunner subscribeToErrorsStreams() {
        return args -> {
            listener.listen(
                    properties.streams().errors(),
                    properties.consumerGroup(),
                    properties.consumerName(),
                    errorsStreamConsumer
            );

            listener.start();
        };
    }

}
