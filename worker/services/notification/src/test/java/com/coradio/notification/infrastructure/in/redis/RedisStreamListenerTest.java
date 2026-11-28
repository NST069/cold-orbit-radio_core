package com.coradio.notification.infrastructure.in.redis;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class RedisStreamListenerTest {

    private static final String STREAM = "error-events";
    private static final String CONSUMER_GROUP = "notification-service";
    private static final String CONSUMER_NAME = "consumer-1";

    @Mock
    private StreamMessageListenerContainer<
            String,
            MapRecord<String, String, String>
            > container;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private RedisStreamHandler handler;

    @Captor
    private ArgumentCaptor<StreamListener<
            String,
            MapRecord<String, String, String>
            >> listenerCaptor;

    @InjectMocks
    private RedisStreamListener listener;

    @Test
    void shouldRegisterListenerSuccessfully() {
        // when
        listener.listen(STREAM, CONSUMER_GROUP, CONSUMER_NAME, handler);

        // then
        verify(container).register(any(), any());
    }

    @Test
    void shouldAcknowledgeAndDeleteMessageWhenHandlerSucceeds() throws Exception {
        // given
        MapRecord<String, String, String> message = createMessage();
        RecordId messageId = message.getId();

        doReturn(true).when(handler).handle(message);

        // when
        executeListener(message);

        // then
        verify(handler).handle(message);

        verify(redisTemplate.opsForStream())
                .acknowledge(STREAM, CONSUMER_GROUP, messageId);

        verify(redisTemplate.opsForStream())
                .delete(STREAM, messageId);
    }

    @Test
    void shouldAcknowledgeAndDeleteMessageWhenHandlerReturnsFalse()
            throws Exception {
        // given
        MapRecord<String, String, String> message = createMessage();
        RecordId messageId = message.getId();

        doReturn(false).when(handler).handle(message);

        // when
        executeListener(message);

        // then
        verify(handler).handle(message);

        verify(redisTemplate.opsForStream())
                .acknowledge(STREAM, CONSUMER_GROUP, messageId);

        verify(redisTemplate.opsForStream())
                .delete(STREAM, messageId);
    }

    @Test
    void shouldNotAcknowledgeOrDeleteMessageWhenHandlerThrowsException()
            throws Exception {
        // given
        MapRecord<String, String, String> message = createMessage();

        doThrow(new RuntimeException("Handler failed"))
                .when(handler).handle(message);

        // when
        executeListener(message);

        // then
        verify(handler).handle(message);

        verifyNoInteractions(redisTemplate);
    }

    @Test
    void shouldStartContainer() {
        // when
        listener.start();

        // then
        verify(container).start();
    }

    private void executeListener(MapRecord<String, String, String> message) {
        listener.listen(STREAM, CONSUMER_GROUP, CONSUMER_NAME, handler);

        verify(container).register(any(), listenerCaptor.capture());

        listenerCaptor.getValue().onMessage(message);
    }

    private MapRecord<String, String, String> createMessage() {
        return StreamRecords.newRecord()
                .in(STREAM)
                .ofMap(Map.of(
                        "eventId", UUID.randomUUID().toString(),
                        "eventType", "ERROR",
                        "payload", "{\"errorMessage\":\"Test error\"}"
                ))
                .withId(RecordId.of("1-0"));
    }
}

