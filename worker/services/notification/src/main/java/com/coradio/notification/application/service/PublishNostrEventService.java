package com.coradio.notification.application.service;

import com.coradio.notification.domain.enums.NostrKind;
import com.coradio.notification.domain.model.NostrEvent;
import com.coradio.notification.domain.model.NostrPost;
import com.coradio.notification.domain.port.in.PublishNostrEventUseCase;
import com.coradio.notification.domain.port.out.messaging.NostrPublisherPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class PublishNostrEventService implements PublishNostrEventUseCase {

    private final NostrPublisherPort nostrPublisher;

    @Override
    public boolean publish(UUID eventId, NostrEvent event, long expiresAt) {

        if (expiresAt >= 0 && expiresAt < Instant.now().getEpochSecond()) {
            log.info("Event {} expired. Skipping", eventId);
            return true;
        }

        try {
            log.info("Received Nostr event: {}", event.postId());

            List<List<String>> tags = new ArrayList<>(event.tags());
            tags.add(List.of("t", "coldorbitradio"));

            NostrPost post = new NostrPost(
                    NostrKind.TEXT_NOTE_KIND.getValue(),
                    event.content(),
                    tags
            );

            return nostrPublisher.publish(post);
        } catch (Exception ex) {
            log.error("Error publishing Nostr event: eventId={}", eventId, ex);
            return false;
        }
    }
}
