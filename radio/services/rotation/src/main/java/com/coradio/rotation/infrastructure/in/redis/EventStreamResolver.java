package com.coradio.rotation.infrastructure.in.redis;

import com.coradio.rotation.infrastructure.exception.InvalidRedisEventException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Slf4j
public class EventStreamResolver {

    private final Map<String, RedisEventHandler> handlers;

    public EventStreamResolver(List<RedisEventHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(
                        RedisEventHandler::eventType,
                        Function.identity()
                ));
    }

    public void handle(RedisEventEnvelope event) {
        if (event == null || event.type() == null || event.type().isBlank()) {
            throw new InvalidRedisEventException("Missing event type");
        }

        RedisEventHandler handler = handlers.get(event.type());

        if (handler == null) {
            throw new InvalidRedisEventException("Unsupported event type: " + event.type());
        }

        handler.handle(event);
    }
}
