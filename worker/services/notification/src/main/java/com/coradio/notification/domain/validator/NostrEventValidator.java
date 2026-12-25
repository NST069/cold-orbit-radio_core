package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.NostrEvent;
import com.coradio.notification.domain.model.NostrIncomingEvent;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class NostrEventValidator implements IncomingEventValidator {

    private final ObjectMapper objectMapper;

    @Override
    public EventType supports() {
        return EventType.DJ_POST_GENERATED;
    }

    @Override
    public void validate(String payload) {
        try {
            NostrIncomingEvent event = objectMapper.readValue(
                    payload,
                    NostrIncomingEvent.class
            );

            if (event.requestId() == null) {
                throw new IllegalArgumentException("Request ID is required");
            }

            if (event.post() == null) {
                throw new IllegalArgumentException("Nostr post is required");
            }

            if (event.post().postId() == null) {
                throw new IllegalArgumentException("Nostr post ID is required");
            }

            if (event.post().content() == null || event.post().content().isBlank()) {
                throw new IllegalArgumentException("Nostr content is required");
            }

        } catch (Exception e) {
            throw new InvalidEventPayloadException(EventType.DJ_POST_GENERATED.name()+" Nostr", e);
        }
    }
}
