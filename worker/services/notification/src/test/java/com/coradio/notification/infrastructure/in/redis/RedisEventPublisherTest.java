package com.coradio.notification.infrastructure.in.redis;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.infrastructure.out.redis.RedisEventPublisher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StreamOperations;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisEventPublisherTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private StreamOperations<String, Object, Object> streamOperations;

    @Mock
    private StreamEvent event;

    @InjectMocks
    private RedisEventPublisher publisher;

    @Test
    void publishToStream_shouldAddEventToRedisStream() {
        // Arrange
        String stream = "incoming-events";
        UUID eventId = UUID.randomUUID();
        EventType eventType = EventType.ERROR;

        when(redisTemplate.opsForStream())
                .thenReturn(streamOperations);

        when(event.eventType()).thenReturn(eventType);
        when(event.eventId()).thenReturn(eventId);
        when(event.payload()).thenReturn("Test payload");
        when(event.createdAt()).thenReturn(1000L);
        when(event.expiresAt()).thenReturn(2000L);

        ArgumentCaptor<Map<String, String>> captor =
                ArgumentCaptor.forClass(Map.class);

        // Act
        publisher.publishToStream(stream, event);

        // Assert
        verify(streamOperations).add(eq(stream), captor.capture());

        Map<String, String> result = captor.getValue();

        assertEquals(5, result.size());
        assertEquals("ERROR", result.get("type"));
        assertEquals(eventId.toString(), result.get("eventId"));
        assertEquals("Test payload", result.get("payload"));
        assertEquals("1000", result.get("createdAt"));
        assertEquals("2000", result.get("expiresAt"));
    }

    @Test
    void publishToStream_shouldPropagateException_whenRedisFails() {
        // Arrange
        String stream = "incoming-events";
        UUID eventId = UUID.randomUUID();
        EventType eventType = EventType.ERROR;

        when(redisTemplate.opsForStream())
                .thenReturn(streamOperations);

        when(event.eventId()).thenReturn(eventId);
        when(event.eventType()).thenReturn(eventType);
        when(event.payload()).thenReturn("Test payload");

        when(streamOperations.add(eq(stream), anyMap()))
                .thenThrow(new RuntimeException("Redis connection failed"));

        // Act & Assert
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> publisher.publishToStream(stream, event)
        );

        assertEquals(
                "Redis connection failed",
                exception.getMessage()
        );
    }
}
