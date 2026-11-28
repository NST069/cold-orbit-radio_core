package com.coradio.notification.application.service;

import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.validator.EventStreamResolver;
import com.coradio.notification.domain.validator.IncomingEventValidatorRegistry;
import com.coradio.notification.infrastructure.in.redis.RedisEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessIncomingEventServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private IncomingEventValidatorRegistry validatorRegistry;

    @Mock
    private RedisEventPublisher publisher;

    @Mock
    private EventStreamResolver streamResolver;

    @Mock
    private StreamEvent event;

    @InjectMocks
    private ProcessIncomingEventService service;

    private String targetStream;

    @BeforeEach
    void setUp() {
        targetStream = "scrobble-events1";
    }

    @Test
    void route_shouldPublishEvent_whenValidationSuccessful() {
        // Arrange
        when(streamResolver.resolve(event.eventType()))
                .thenReturn(targetStream);

        // Act
        boolean result = service.route(event);

        // Assert
        assertTrue(result);

        verify(validatorRegistry.get(event.eventType()))
                .validate(event.payload());

        verify(streamResolver).resolve(event.eventType());

        verify(publisher).publishToStream(targetStream, event);
    }

    @Test
    void route_shouldNotPublishEvent_whenValidationFails() {
        // Arrange
        when(validatorRegistry.get(event.eventType()))
                .thenThrow(new IllegalArgumentException("Invalid payload"));

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> service.route(event)
        );

        verifyNoInteractions(streamResolver, publisher);
    }

    @Test
    void route_shouldNotPublishEvent_whenStreamResolutionFails() {
        // Arrange
        when(streamResolver.resolve(event.eventType()))
                .thenThrow(new IllegalArgumentException("Unknown event type"));

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> service.route(event)
        );

        verify(validatorRegistry.get(event.eventType()))
                .validate(event.payload());

        verify(streamResolver).resolve(event.eventType());

        verifyNoInteractions(publisher);
    }

    @Test
    void route_shouldPropagateException_whenPublishingFails() {
        // Arrange
        when(streamResolver.resolve(event.eventType()))
                .thenReturn(targetStream);

        doThrow(new RuntimeException("Redis connection failed"))
                .when(publisher)
                .publishToStream(targetStream, event);

        // Act & Assert
        assertThrows(
                RuntimeException.class,
                () -> service.route(event)
        );

        verify(validatorRegistry.get(event.eventType()))
                .validate(event.payload());

        verify(streamResolver).resolve(event.eventType());

        verify(publisher).publishToStream(targetStream, event);
    }
}
