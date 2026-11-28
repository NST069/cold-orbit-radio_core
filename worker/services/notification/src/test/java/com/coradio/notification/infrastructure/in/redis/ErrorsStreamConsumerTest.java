package com.coradio.notification.infrastructure.in.redis;

import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.port.in.ProcessErrorEventUseCase;
import com.coradio.notification.infrastructure.in.redis.errors.ErrorsStreamConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ErrorsStreamConsumerTest {

    @Mock
    private RedisStreamConsumer consumer;

    @Mock
    private ProcessErrorEventUseCase processErrorEventService;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private RedisStreamProperties properties;

    @Mock
    private StreamEvent event;

    @Mock
    private MapRecord<String, String, String> message;

    @InjectMocks
    private ErrorsStreamConsumer errorsStreamConsumer;

    private UUID eventId;
    private String payload;

    @BeforeEach
    void setUp() {
        eventId = UUID.randomUUID();
        payload = """
                {
                    "errorMessage": "Redis connection failed"
                }
                """;
    }

    @Test
    void getStream_shouldReturnErrorsStream() {
        // Arrange
        when(properties.streams().errors())
                .thenReturn("errors-events");

        // Act
        String result = errorsStreamConsumer.getStream();

        // Assert
        assertEquals("errors-events", result);
    }

    @Test
    void handle_shouldProcessErrorEvent_whenPayloadIsValid() {
        // Arrange
        when(event.eventId()).thenReturn(eventId);
        when(event.payload()).thenReturn(payload);
        when(consumer.handle(message)).thenReturn(event);
        when(processErrorEventService.handle(
                eq(eventId),
                any(ErrorEvent.class)
        )).thenReturn(true);

        // Act
        boolean result = errorsStreamConsumer.handle(message);

        // Assert
        assertTrue(result);

        ArgumentCaptor<ErrorEvent> captor =
                ArgumentCaptor.forClass(ErrorEvent.class);

        verify(processErrorEventService)
                .handle(eq(eventId), captor.capture());

        assertEquals(
                "Redis connection failed",
                captor.getValue().errorMessage()
        );
    }

    @Test
    void handle_shouldReturnFalse_whenErrorProcessingFails() {
        // Arrange
        when(event.eventId()).thenReturn(eventId);
        when(event.payload()).thenReturn(payload);
        when(consumer.handle(message)).thenReturn(event);

        when(processErrorEventService.handle(
                eq(eventId),
                any(ErrorEvent.class)
        )).thenReturn(false);

        // Act
        boolean result = errorsStreamConsumer.handle(message);

        // Assert
        assertFalse(result);

        verify(processErrorEventService)
                .handle(eq(eventId), any(ErrorEvent.class));
    }

    @Test
    void handle_shouldThrowIllegalArgumentException_whenPayloadInvalid() {
        // Arrange
        when(consumer.handle(message)).thenReturn(event);
        when(event.payload()).thenReturn("invalid json");

        // Act
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> errorsStreamConsumer.handle(message)
        );

        // Assert
        assertEquals(
                "Failed to deserialize error event",
                exception.getMessage()
        );

        verifyNoInteractions(processErrorEventService);
    }

    @Test
    void handle_shouldPropagateException_whenConsumerFails() {
        // Arrange
        when(consumer.handle(message))
                .thenThrow(new RuntimeException("Redis error"));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> errorsStreamConsumer.handle(message)
        );

        assertEquals("Redis error", exception.getMessage());

        verifyNoInteractions(processErrorEventService);
    }
}
