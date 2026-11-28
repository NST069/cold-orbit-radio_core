package com.coradio.notification.infrastructure.in.redis;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import java.util.List;

@Slf4j
public class RedisStreamInitializer {

    private final StringRedisTemplate redisTemplate;

    private final StreamMessageListenerContainer<String, MapRecord<String, String, String>> container;

    private final RedisStreamProperties properties;

    private final List<RedisStreamHandler> handlers;

    public RedisStreamInitializer(
            StringRedisTemplate redisTemplate,
            StreamMessageListenerContainer<String, MapRecord<String, String, String>> container,
            RedisStreamProperties properties,
            List<RedisStreamHandler> handlers
    ) {
        this.redisTemplate = redisTemplate;
        this.container = container;
        this.properties = properties;
        this.handlers = handlers;
    }

    public void initialize() {
        for (RedisStreamHandler streamHandler : handlers) {
            createConsumerGroup(streamHandler.getStream());

            subscribeToStream(streamHandler);
        }
        container.start();

        log.info("Redis stream listener started");
    }

    private void createConsumerGroup(String stream) {
        String group = properties.consumerGroup();

        try {
            redisTemplate.opsForStream()
                    .createGroup(
                            stream,
                            ReadOffset.from("0-0"),
                            group
                    );

            log.info("Created Redis consumer group {} for stream {}", group, stream
            );

        } catch (Exception e) {
            if (isGroupAlreadyExists(e)) {
                log.debug("Redis consumer group {} already exists for stream {}", group, stream);
                return;
            }

            throw e;
        }
    }

    private void subscribeToStream(RedisStreamHandler streamHandler) {
        String group = properties.consumerGroup();
        String consumer = properties.consumerName();

        log.info("Subscribing to Redis stream {} with group {} and consumer {}", streamHandler.getStream(), group, consumer);

        container.receive(
                Consumer.from(group, consumer),
                StreamOffset.create(
                        streamHandler.getStream(),
                        ReadOffset.lastConsumed()
                ),
                streamHandler::handle
        );
    }

    private boolean isGroupAlreadyExists(Exception exception) {
        Throwable current = exception;

        while (current != null) {
            if (current.getMessage() != null && current.getMessage().contains("BUSYGROUP")) {
                return true;
            }

            current = current.getCause();
        }

        return false;
    }
}
