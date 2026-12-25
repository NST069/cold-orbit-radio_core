package com.coradio.notification.infrastructure.in.redis;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class StreamMessageAcknowledger {

    private final RedisTemplate<String, String> redisTemplate;

    public void acknowledgeAndDelete(
            String stream,
            String consumerGroup,
            RecordId messageId
    ) {
        List<Object> results = redisTemplate.execute(
                new SessionCallback<>() {
                    @Override
                    @SuppressWarnings("unchecked")
                    public List<Object> execute(RedisOperations operations) {
                        operations.multi();

                        operations.opsForStream().acknowledge(
                                stream,
                                consumerGroup,
                                messageId
                        );

                        operations.opsForStream().delete(
                                stream,
                                messageId
                        );

                        return operations.exec();
                    }
                }
        );

        if (results == null || results.isEmpty() || !Long.valueOf(1).equals(results.getFirst())) {
            throw new IllegalStateException("Failed to acknowledge Redis stream message: " + messageId);
        }

        log.debug(
                "Redis message acknowledged and deleted: stream={}, group={}, id={}",
                stream,
                consumerGroup,
                messageId
        );
    }
}
