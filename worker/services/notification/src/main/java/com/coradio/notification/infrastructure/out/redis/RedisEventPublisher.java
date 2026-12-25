package com.coradio.notification.infrastructure.out.redis;

import com.coradio.notification.domain.model.StreamEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class RedisEventPublisher {

    private final RedisTemplate<String, String> redisTemplate;

    public void publishToStream(String stream, StreamEvent event){

        redisTemplate.opsForStream().add(
                stream,
                Map.of("type", event.eventType().name(),
                        "eventId", event.eventId().toString(),
                        "payload", event.payload(),
                        "createdAt", "" + event.createdAt(),
                        "expiresAt", "" + event.expiresAt()
                )
        );
    }

}
