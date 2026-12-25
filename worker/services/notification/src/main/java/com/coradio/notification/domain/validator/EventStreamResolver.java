package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.infrastructure.in.redis.RedisStreamProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
@RequiredArgsConstructor
public class EventStreamResolver {

    private final RedisStreamProperties properties;

    public List<String> resolve(EventType eventType) {
        return switch (eventType) {
            case SCROBBLE, NOW_PLAYING -> List.of(properties.streams().scrobble());
            case ERROR -> List.of(properties.streams().errors());
            case DJ_POST_GENERATED -> List.of(properties.streams().nostr());
            default -> null;
        };
    }
}
