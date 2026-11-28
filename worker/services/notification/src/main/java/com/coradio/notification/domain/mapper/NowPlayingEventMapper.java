package com.coradio.notification.domain.mapper;

import com.coradio.notification.application.dto.request.ScrobbleTrackDto;
import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.enums.ScrobblerProvider;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.infrastructure.exception.EventMappingException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class NowPlayingEventMapper implements EventMapper {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public EventType supports() {
        return EventType.NOW_PLAYING;
    }

    @Override
    public List<StreamEvent> map(StreamEvent event) {
        try {
            List<StreamEvent> events = new ArrayList<>();

            ScrobbleTrackDto track = objectMapper.readValue(
                    event.payload(),
                    ScrobbleTrackDto.class
            );

            for (ScrobblerProvider provider : ScrobblerProvider.values()) {
                ScrobbleTrack payload = new ScrobbleTrack(
                        track.trackId(),
                        provider,
                        track.artist(),
                        track.title(),
                        track.album(),
                        track.duration()
                );

                String json = objectMapper.writeValueAsString(payload);

                events.add(
                        new StreamEvent(
                                event.eventId(),
                                event.eventType(),
                                json,
                                event.createdAt(),
                                event.expiresAt()
                        )
                );
            }

            return events;
        } catch (JsonProcessingException e) {
            throw new EventMappingException(event.eventType(), e);
        }
    }
}
