package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class NowPlayingEventValidatorTest {

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private NowPlayingEventValidator validator;

    @Test
    void shouldSupportNowPlayingEventType() {
        // when
        EventType result = validator.supports();

        // then
        assertThat(result).isEqualTo(EventType.NOW_PLAYING);
    }

    @Test
    void shouldValidatePayloadSuccessfully() throws Exception {
        // given
        String payload = """
                {
                    "artist": "Test Artist",
                    "track": "Test Track"
                }
                """;

        ScrobbleTrack track = mock(ScrobbleTrack.class);

        when(objectMapper.readValue(payload, ScrobbleTrack.class))
                .thenReturn(track);

        // when / then
        assertThatCode(() -> validator.validate(payload))
                .doesNotThrowAnyException();

        verify(objectMapper).readValue(payload, ScrobbleTrack.class);
    }

    @Test
    void shouldThrowInvalidEventPayloadExceptionWhenDeserializationFails()
            throws Exception {
        // given
        String payload = "invalid-json";

        JsonProcessingException cause =
                new JsonParseException(null, "Invalid JSON");

        when(objectMapper.readValue(payload, ScrobbleTrack.class))
                .thenThrow(cause);

        // when / then
        assertThatThrownBy(() -> validator.validate(payload))
                .isInstanceOf(InvalidEventPayloadException.class);

        verify(objectMapper).readValue(payload, ScrobbleTrack.class);
    }
}

