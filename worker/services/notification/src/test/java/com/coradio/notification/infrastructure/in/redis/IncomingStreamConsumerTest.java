package com.coradio.notification.infrastructure.in.redis;

import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.port.in.ProcessIncomingEventUseCase;
import com.coradio.notification.infrastructure.in.redis.incoming.IncomingStreamConsumer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomingStreamConsumerTest {

    @Mock
    private RedisStreamConsumer consumer;

    @Mock
    private ProcessIncomingEventUseCase processIncomingEventService;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private RedisStreamProperties properties;

    @Mock
    private StreamEvent event;

    @Mock
    private MapRecord<String, String, String> message;

    @InjectMocks
    private IncomingStreamConsumer incomingStreamConsumer;

    @Test
    void getStream_shouldReturnIncomingStream() {
        // Arrange
        when(properties.streams().incoming())
                .thenReturn("incoming-events");

        // Act
        String result = incomingStreamConsumer.getStream();

        // Assert
        assertEquals("incoming-events", result);
    }

    @Test
    void handle_shouldReturnTrue_whenEventRoutedSuccessfully() {
        // Arrange
        when(consumer.handle(message)).thenReturn(event);
        when(processIncomingEventService.route(event))
                .thenReturn(true);

        // Act
        boolean result = incomingStreamConsumer.handle(message);

        // Assert
        assertTrue(result);

        verify(consumer).handle(message);
        verify(processIncomingEventService).route(event);
    }

    @Test
    void handle_shouldReturnFalse_whenEventRoutingFails() {
        // Arrange
        when(consumer.handle(message)).thenReturn(event);
        when(processIncomingEventService.route(event))
                .thenReturn(false);

        // Act
        boolean result = incomingStreamConsumer.handle(message);

        // Assert
        assertFalse(result);

        verify(consumer).handle(message);
        verify(processIncomingEventService).route(event);
    }

    @Test
    void handle_shouldPropagateException_whenConsumerFails() {
        // Arrange
        when(consumer.handle(message))
                .thenThrow(new RuntimeException("Redis error"));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> incomingStreamConsumer.handle(message)
        );

        assertEquals("Redis error", exception.getMessage());

        verifyNoInteractions(processIncomingEventService);
    }

    @Test
    void handle_shouldPropagateException_whenEventRoutingFails() {
        // Arrange
        when(consumer.handle(message)).thenReturn(event);

        when(processIncomingEventService.route(event))
                .thenThrow(new RuntimeException("Routing failed"));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> incomingStreamConsumer.handle(message)
        );

        assertEquals("Routing failed", exception.getMessage());

        verify(consumer).handle(message);
        verify(processIncomingEventService).route(event);
    }
}
