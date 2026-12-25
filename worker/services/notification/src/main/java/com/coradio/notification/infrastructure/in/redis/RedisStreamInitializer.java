package com.coradio.notification.infrastructure.in.redis;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class RedisStreamInitializer {

    private final StringRedisTemplate redisTemplate;
    private final RedisStreamProperties properties;
    private final RedisStreamListener listener;
    private final List<RedisStreamHandler> handlers;

    @PostConstruct
    public void initialize() {
        for (RedisStreamHandler handler : handlers) {
            createConsumerGroup(handler.getStream());
        }

        listener.initialize(handlers);

        log.info("Redis stream consumers initialized");
    }

    private void createConsumerGroup(String stream) {
        try {
            redisTemplate.opsForStream().createGroup(
                    stream,
                    ReadOffset.from("0-0"),
                    properties.consumerGroup()
            );

            log.info(
                    "Created Redis consumer group {} for stream {}",
                    properties.consumerGroup(),
                    stream
            );

        } catch (Exception e) {
            if (isGroupAlreadyExists(e)) {
                log.debug(
                        "Redis consumer group already exists: stream={}",
                        stream
                );
                return;
            }

            throw e;
        }
    }

    private boolean isGroupAlreadyExists(Exception exception) {
        Throwable current = exception;

        while (current != null) {
            if (current.getMessage() != null
                    && current.getMessage().contains("BUSYGROUP")) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}
