package com.coradio.notification.infrastructure.in.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisStreamListener {

    private static final String INITIAL_PENDING_OFFSET = "0-0";

    private final StringRedisTemplate redisTemplate;
    private final RedisStreamProperties properties;
    private final StreamMessageAcknowledger acknowledger;

    private final Map<String, String> pendingOffsets = new ConcurrentHashMap<>();
    private final Set<String> pendingRecoveryCompleted = ConcurrentHashMap.newKeySet();

    private List<RedisStreamHandler> handlers = List.of();

    public void initialize(List<RedisStreamHandler> handlers) {
        this.handlers = List.copyOf(handlers);

        for (RedisStreamHandler handler : handlers) {
            String stream = handler.getStream();
            pendingOffsets.put(stream, INITIAL_PENDING_OFFSET);
        }
    }

    @Scheduled(fixedDelayString = "${notification.redis.poll-interval:1000ms}")
    public void consume() {
        for (RedisStreamHandler handler : handlers) {
            String stream = handler.getStream();

            if (!pendingRecoveryCompleted.contains(stream)) {
                consumePending(handler);
            } else {
                consumeNewMessages(handler);
            }
        }
    }

    private void consumePending(RedisStreamHandler handler) {
        String stream = handler.getStream();

        List<MapRecord<String, Object, Object>> records = read(
                stream,
                ReadOffset.from(pendingOffsets.get(stream)),
                false
        );

        if (records == null || records.isEmpty()) {
            pendingRecoveryCompleted.add(stream);

            log.info("Redis pending recovery completed: stream={}", stream);
            return;
        }

        for (MapRecord<String, Object, Object> record : records) {
            pendingOffsets.put(stream, record.getId().getValue());
            process(stream, record, handler);
        }
    }

    private void consumeNewMessages(RedisStreamHandler handler) {
        String stream = handler.getStream();

        List<MapRecord<String, Object, Object>> records = read(
                stream,
                ReadOffset.lastConsumed(),
                true
        );

        if (records == null || records.isEmpty()) {
            return;
        }

        for (MapRecord<String, Object, Object> record : records) {
            process(stream, record, handler);
        }
    }

    private List<MapRecord<String, Object, Object>> read(
            String stream,
            ReadOffset offset,
            boolean block
    ) {
        StreamReadOptions options = StreamReadOptions.empty()
                .count(properties.batchSize());

        if (block) {
            options = options.block(properties.pollTimeout());
        }

        return redisTemplate.opsForStream().read(
                Consumer.from(
                        properties.consumerGroup(),
                        properties.consumerName()
                ),
                options,
                StreamOffset.create(stream, offset)
        );
    }

    private void process(
            String stream,
            MapRecord<String, Object, Object> record,
            RedisStreamHandler handler
    ) {
        try {
            boolean success = handler.handle(convertRecord(record, stream));

            if (!success) {
                log.warn(
                        "Redis message processing failed, keeping pending: stream={}, id={}",
                        stream,
                        record.getId()
                );
                return;
            }

            acknowledger.acknowledgeAndDelete(
                    stream,
                    properties.consumerGroup(),
                    record.getId()
            );

            log.debug(
                    "Redis message processed: stream={}, id={}",
                    stream,
                    record.getId()
            );

        } catch (Exception e) {
            log.error(
                    "Redis message processing failed, keeping pending: stream={}, id={}",
                    stream,
                    record.getId(),
                    e
            );
        }
    }

    private MapRecord<String, String, String> convertRecord(
            MapRecord<String, Object, Object> record,
            String stream
    ) {
        Map<String, String> values = record.getValue().entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> entry.getKey().toString(),
                        entry -> Objects.toString(entry.getValue(), null)
                ));

        return MapRecord.create(stream, values)
                .withId(record.getId());
    }
}