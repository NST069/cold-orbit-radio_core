package com.coradio.rotation.application.service;

import com.coradio.rotation.application.service.outbox.OutboxService;
import com.coradio.rotation.domain.enums.NotificationEvent;
import com.coradio.rotation.domain.model.event.ScrobbleTrack;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ScrobbleService {

    @Value("${notification.stream}")
    private String DESTINATION;

    private final OutboxService outboxService;

    private final ObjectMapper objectMapper;

    public void publish(
            NotificationEvent eventType,
            UUID trackId,
            String artist,
            String title,
            String album,
            long duration,
            Instant playedAt
    ) {
        log.debug("Sending event {} to scrobblers. trackId: {}", eventType, trackId);

        String payload = objectMapper.writeValueAsString(new ScrobbleTrack(
                        trackId,
                        artist,
                        title,
                        album,
                        duration
                ));

        outboxService.enqueue(//if expired no posting
                UUID.randomUUID(),
                eventType.name(),
                DESTINATION,
                payload,
                playedAt,
                eventType == NotificationEvent.NOW_PLAYING ? playedAt.plus(duration, ChronoUnit.SECONDS) : null
        );
    }
}
