package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class NowPlayingEventValidator implements IncomingEventValidator {

    private final ObjectMapper objectMapper;

    @Override
    public EventType supports() {
        return EventType.NOW_PLAYING;
    }

    @Override
    public void validate(String payload) {
        try {
            ScrobbleTrack track = objectMapper.readValue(
                    payload,
                    ScrobbleTrack.class
            );

        } catch (Exception e) {
            throw new InvalidEventPayloadException(EventType.NOW_PLAYING.name(), e);
        }
    }

}
