package com.coradio.notification.infrastructure.in.redis.errors;

import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.port.in.ProcessErrorEventUseCase;
import com.coradio.notification.infrastructure.in.redis.RedisStreamConsumer;
import com.coradio.notification.infrastructure.in.redis.RedisStreamHandler;
import com.coradio.notification.infrastructure.in.redis.RedisStreamProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ErrorsStreamConsumer implements RedisStreamHandler {

    private final RedisStreamConsumer consumer;

    private final ProcessErrorEventUseCase processErrorEventService;

    private final RedisStreamProperties properties;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private ErrorEvent deserialize(String payload) {
        try {
            return objectMapper.readValue(
                    payload,
                    ErrorEvent.class
            );
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to deserialize error event", e);
        }
    }

    @Override
    public String getStream() {
        return properties.streams().errors();
    }

    @Override
    public boolean handle(MapRecord<String, String, String> message) {
        StreamEvent event = consumer.handle(message);

        ErrorEvent error = deserialize(event.payload());

        return processErrorEventService.handle(event.eventId(), error);
    }
}
