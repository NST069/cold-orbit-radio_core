package com.coradio.notification.infrastructure.in.redis.messaging.nostr;

import com.coradio.notification.domain.model.NostrIncomingEvent;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.port.in.PublishNostrEventUseCase;
import com.coradio.notification.infrastructure.in.redis.RedisStreamConsumer;
import com.coradio.notification.infrastructure.in.redis.RedisStreamHandler;
import com.coradio.notification.infrastructure.in.redis.RedisStreamProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class NostrStreamConsumer implements RedisStreamHandler {

    private final RedisStreamConsumer consumer;

    private final PublishNostrEventUseCase publishNostrEventService;

    private final RedisStreamProperties properties;

    private final ObjectMapper objectMapper;

    private <T> T deserialize(String payload, Class<T> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to deserialize event", e);
        }
    }

    @Override
    public String getStream() {
        return properties.streams().nostr();
    }

    @Override
    public boolean handle(MapRecord<String, String, String> message) {
        StreamEvent event = consumer.handle(message);

        NostrIncomingEvent incoming = deserialize(event.payload(), NostrIncomingEvent.class);

        return publishNostrEventService.publish(event.eventId(), incoming.post(), event.expiresAt());
    }
}
