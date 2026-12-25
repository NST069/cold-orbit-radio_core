package com.coradio.rotation.infrastructure.in.redis;

import com.coradio.rotation.infrastructure.exception.InvalidRedisEventException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisStreamConsumer {

    private static final String INITIAL_PENDING_OFFSET = "0-0";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final DjProperties properties;
    private final EventStreamResolver eventStreamResolver;

    private String pendingOffset = INITIAL_PENDING_OFFSET;
    private boolean pendingRecoveryCompleted;

    private DjProperties.StrategyResponse config() {
        return properties.strategyResponse();
    }

    @PostConstruct
    public void initialize() {
        String stream = config().stream();
        String group = config().consumerGroup();

        try {
            redisTemplate.opsForStream().createGroup(
                    stream,
                    ReadOffset.latest(),
                    group
            );

            log.info("Redis consumer group created: {}", group);

        } catch (RedisSystemException e) {
            if (isGroupAlreadyExists(e)) {
                log.debug("Redis consumer group already exists: {}", group);
            } else {
                throw e;
            }
        }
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

    @Scheduled(fixedDelayString = "${dj.strategy-response.poll-interval:1000ms}")
    public void consume() {
        if (!pendingRecoveryCompleted) {
            consumePending();
            return;
        }

        consumeNewMessages();
    }

    private void consumePending() {
        List<MapRecord<String, Object, Object>> records = read(
                ReadOffset.from(pendingOffset)
        );

        if (records.isEmpty()) {
            pendingRecoveryCompleted = true;
            log.info("Redis pending recovery completed");
            return;
        }

        for (MapRecord<String, Object, Object> record : records) {
            pendingOffset = record.getId().getValue();
            process(record);
        }
    }

    private void consumeNewMessages() {
        List<MapRecord<String, Object, Object>> records = read(
                ReadOffset.lastConsumed()
        );

        for (MapRecord<String, Object, Object> record : records) {
            process(record);
        }
    }

    private List<MapRecord<String, Object, Object>> read(ReadOffset offset) {
        return redisTemplate.opsForStream().read(
                Consumer.from(
                        config().consumerGroup(),
                        config().consumerName()
                ),
                StreamReadOptions.empty()
                        .count(config().batchSize())
                        .block(config().pollTimeout()),
                StreamOffset.create(config().stream(), offset)
        );
    }

    private void process(MapRecord<String, Object, Object> record) {
        try {
            RedisEventEnvelope event = objectMapper.convertValue(
                    record.getValue(),
                    RedisEventEnvelope.class
            );

            log.debug("Got redis event: {}", event);

            eventStreamResolver.handle(event);

            acknowledgeAndDelete(record);

            log.debug(
                    "Redis event processed: type={}, id={}",
                    event.type(),
                    record.getId()
            );

        } catch (InvalidRedisEventException e) {
            log.warn(
                    "Invalid Redis event, deleting: id={}, reason={}",
                    record.getId(),
                    e.getMessage()
            );

            acknowledgeAndDelete(record);

        } catch (Exception e) {
            log.error(
                    "Redis event processing failed, keeping pending: id={}",
                    record.getId(),
                    e
            );
        }
    }

    private void acknowledgeAndDelete(MapRecord<String, Object, Object> record) {
        StreamOperations<String, Object, Object> operations =
                redisTemplate.opsForStream();

        operations.acknowledge(
                config().stream(),
                config().consumerGroup(),
                record.getId()
        );

        operations.delete(
                config().stream(),
                record.getId()
        );
    }
}
