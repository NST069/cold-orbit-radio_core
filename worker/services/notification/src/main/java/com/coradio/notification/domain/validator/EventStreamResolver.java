package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.infrastructure.in.redis.RedisStreamProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventStreamResolver {

    private final RedisStreamProperties properties;

    public String resolve(EventType eventType) {
        return switch (eventType) {
            case SCROBBLE, NOW_PLAYING -> properties.streams().scrobble();
            case ERROR -> properties.streams().errors();
            default -> null;
        };
    }
}
