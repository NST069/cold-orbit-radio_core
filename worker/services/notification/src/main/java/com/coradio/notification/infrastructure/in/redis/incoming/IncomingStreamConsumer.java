package com.coradio.notification.infrastructure.in.redis.incoming;

import com.coradio.notification.domain.port.in.ProcessIncomingEventUseCase;
import com.coradio.notification.infrastructure.in.redis.RedisStreamConsumer;
import com.coradio.notification.infrastructure.in.redis.RedisStreamHandler;
import com.coradio.notification.infrastructure.in.redis.RedisStreamProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class IncomingStreamConsumer implements RedisStreamHandler {

    private final RedisStreamConsumer consumer;

    private final ProcessIncomingEventUseCase processIncomingEventService;

    private final RedisStreamProperties properties;

    @Override
    public String getStream() {
        return properties.streams().incoming();
    }

    @Override
    public boolean handle(MapRecord<String, String, String> message) {
        return processIncomingEventService.route(consumer.handle(message));
    }
}
