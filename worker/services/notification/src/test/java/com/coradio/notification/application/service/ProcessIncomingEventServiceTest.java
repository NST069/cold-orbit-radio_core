package com.coradio.notification.application.service;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.mapper.EventMapperRegistry;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.validator.EventStreamResolver;
import com.coradio.notification.domain.validator.IncomingEventValidator;
import com.coradio.notification.domain.validator.IncomingEventValidatorRegistry;
import com.coradio.notification.infrastructure.out.redis.RedisEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class ProcessIncomingEventServiceTest {

    @Mock
    private IncomingEventValidatorRegistry validatorRegistry;

    @Mock
    private EventMapperRegistry eventMapperRegistry;

    @Mock
    private RedisEventPublisher publisher;

    @Mock
    private EventStreamResolver streamResolver;

    @Mock
    private IncomingEventValidator validator;

    @InjectMocks
    private ProcessIncomingEventService service;

    @Test
    void shouldRouteSingleEventSuccessfully() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);
        StreamEvent mappedEvent = createEvent(EventType.SEND_EMAIL);
        String targetStream = "email-events";

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenReturn(List.of(mappedEvent));
        when(streamResolver.resolve(EventType.SEND_EMAIL))
                .thenReturn(List.of(targetStream));

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isTrue();

        verify(validatorRegistry).get(EventType.ERROR);
        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);
        verify(streamResolver).resolve(EventType.SEND_EMAIL);
        verify(publisher).publishToStream(targetStream, mappedEvent);
    }

    @Test
    void shouldRouteMultipleEventsSuccessfully() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);

        StreamEvent firstMappedEvent = createEvent(EventType.SEND_EMAIL);
        StreamEvent secondMappedEvent = createEvent(EventType.NOW_PLAYING);

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenReturn(List.of(firstMappedEvent, secondMappedEvent));
        when(streamResolver.resolve(EventType.SEND_EMAIL))
                .thenReturn(List.of("email-events"));
        when(streamResolver.resolve(EventType.NOW_PLAYING))
                .thenReturn(List.of("now-playing-events"));

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isTrue();

        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);

        verify(streamResolver).resolve(EventType.SEND_EMAIL);
        verify(streamResolver).resolve(EventType.NOW_PLAYING);

        verify(publisher).publishToStream("email-events", firstMappedEvent);
        verify(publisher).publishToStream("now-playing-events", secondMappedEvent);

        verifyNoMoreInteractions(publisher);
    }

    @Test
    void shouldReturnTrueWhenMapperReturnsEmptyList() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenReturn(List.of());

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isTrue();

        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);

        verifyNoInteractions(streamResolver, publisher);
    }

    @Test
    void shouldReturnFalseWhenValidatorThrowsException() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        doThrow(new IllegalArgumentException("Invalid payload"))
                .when(validator).validate(event.payload());

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isFalse();

        verify(validator).validate(event.payload());

        verifyNoInteractions(eventMapperRegistry, streamResolver, publisher);
    }

    @Test
    void shouldReturnFalseWhenMapperThrowsException() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenThrow(new IllegalArgumentException("Mapping failed"));

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isFalse();

        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);

        verifyNoInteractions(streamResolver, publisher);
    }

    @Test
    void shouldReturnFalseWhenStreamResolverThrowsException() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);
        StreamEvent mappedEvent = createEvent(EventType.SEND_EMAIL);

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenReturn(List.of(mappedEvent));
        when(streamResolver.resolve(EventType.SEND_EMAIL))
                .thenThrow(new IllegalArgumentException("Unknown event type"));

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isFalse();

        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);
        verify(streamResolver).resolve(EventType.SEND_EMAIL);

        verifyNoInteractions(publisher);
    }

    @Test
    void shouldReturnFalseWhenPublisherThrowsException() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);
        StreamEvent mappedEvent = createEvent(EventType.SEND_EMAIL);

        String targetStream = "email-events";

        when(validatorRegistry.get(EventType.ERROR))
                .thenReturn(validator);
        when(eventMapperRegistry.map(event))
                .thenReturn(List.of(mappedEvent));
        when(streamResolver.resolve(EventType.SEND_EMAIL))
                .thenReturn(List.of(targetStream));

        doThrow(new RuntimeException("Redis unavailable"))
                .when(publisher).publishToStream(targetStream, mappedEvent);

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isFalse();

        verify(validator).validate(event.payload());
        verify(eventMapperRegistry).map(event);
        verify(streamResolver).resolve(EventType.SEND_EMAIL);
        verify(publisher).publishToStream(targetStream, mappedEvent);
    }

    @Test
    void shouldReturnFalseWhenValidatorRegistryThrowsException() {
        // given
        StreamEvent event = createEvent(EventType.ERROR);

        when(validatorRegistry.get(EventType.ERROR))
                .thenThrow(new IllegalArgumentException("Validator not found"));

        // when
        boolean result = service.route(event);

        // then
        assertThat(result).isFalse();

        verify(validatorRegistry).get(EventType.ERROR);

        verifyNoInteractions(
                validator,
                eventMapperRegistry,
                streamResolver,
                publisher
        );
    }

    private StreamEvent createEvent(EventType eventType) {
        long now = System.currentTimeMillis();

        return new StreamEvent(
                UUID.randomUUID(),
                eventType,
                "{\"message\":\"Test event\"}",
                now,
                now + 3600
        );
    }
}
