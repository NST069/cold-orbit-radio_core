package com.coradio.notification.domain.validator;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.ScrobbleTrack;
import com.coradio.notification.infrastructure.exception.InvalidEventPayloadException;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    void supports_shouldReturnNowPlayingEventType() {
        // Act
        EventType result = validator.supports();

        // Assert
        assertEquals(EventType.NOW_PLAYING, result);
    }

    @Test
    void validate_shouldNotThrowException_whenPayloadIsValid() throws Exception {
        // Arrange
        String payload = """
                {
                    "artist": "Test Artist",
                    "title": "Test Track"
                }
                """;

        ScrobbleTrack track = mock(ScrobbleTrack.class);

        when(objectMapper.readValue(payload, ScrobbleTrack.class))
                .thenReturn(track);

        // Act & Assert
        assertDoesNotThrow(() -> validator.validate(payload));

        verify(objectMapper).readValue(payload, ScrobbleTrack.class);
    }

    @Test
    void validate_shouldThrowInvalidEventPayloadException_whenPayloadIsInvalid() throws Exception {
        // Arrange
        String payload = "invalid json";

        when(objectMapper.readValue(payload, ScrobbleTrack.class))
                .thenThrow(new JsonProcessingException("Invalid JSON") {});

        // Act & Assert
        InvalidEventPayloadException exception = assertThrows(
                InvalidEventPayloadException.class,
                () -> validator.validate(payload)
        );

        assertEquals(EventType.NOW_PLAYING.name(), exception.getMessage());
        assertNotNull(exception.getCause());

        verify(objectMapper).readValue(payload, ScrobbleTrack.class);
    }

    @Test
    void validate_shouldWrapException_whenObjectMapperFails() throws Exception {
        // Arrange
        String payload = """
                {
                    "artist": "Test Artist",
                    "title": "Test Track"
                }
                """;

        RuntimeException cause = new RuntimeException("Unexpected error");

        when(objectMapper.readValue(payload, ScrobbleTrack.class))
                .thenThrow(cause);

        // Act & Assert
        InvalidEventPayloadException exception = assertThrows(
                InvalidEventPayloadException.class,
                () -> validator.validate(payload)
        );
        System.out.println(exception);

        assertSame(cause, exception.getCause());
    }
}
