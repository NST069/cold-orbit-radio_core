package com.coradio.notification.infrastructure.in.redis;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamListener;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisStreamInitializerTest {

    private static final String CONSUMER_GROUP = "notification-service";
    private static final String CONSUMER_NAME = "consumer-1";

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private StringRedisTemplate redisTemplate;

    @Mock
    private StreamMessageListenerContainer<
            String,
            MapRecord<String, String, String>
            > container;

    @Mock
    private RedisStreamProperties properties;

    @Mock
    private RedisStreamHandler handler;

    @InjectMocks
    private RedisStreamInitializer initializer;

    @BeforeEach
    void setUp() {
        when(properties.consumerGroup()).thenReturn(CONSUMER_GROUP);
        when(properties.consumerName()).thenReturn(CONSUMER_NAME);
    }

    @Test
    void shouldInitializeStreamSuccessfully() {
        // given
        String stream = "error-events";

        when(handler.getStream()).thenReturn(stream);

        // when
        initializer.initialize();

        // then
        verify(redisTemplate.opsForStream()).createGroup(
                stream,
                ReadOffset.from("0-0"),
                CONSUMER_GROUP
        );

        verify(container).receive(
                eq(Consumer.from(CONSUMER_GROUP, CONSUMER_NAME)),
                eq(StreamOffset.create(stream, ReadOffset.lastConsumed())),
                any(StreamListener.class)
        );

        verify(container).start();
    }

    @Test
    void shouldInitializeMultipleStreams() {
        // given
        RedisStreamHandler secondHandler = mock(RedisStreamHandler.class);

        when(handler.getStream()).thenReturn("error-events");
        when(secondHandler.getStream()).thenReturn("scrobble-events");

        initializer = new RedisStreamInitializer(
                redisTemplate,
                container,
                properties,
                List.of(handler, secondHandler)
        );

        // when
        initializer.initialize();

        // then
        verify(redisTemplate.opsForStream()).createGroup(
                "error-events",
                ReadOffset.from("0-0"),
                CONSUMER_GROUP
        );

        verify(redisTemplate.opsForStream()).createGroup(
                "scrobble-events",
                ReadOffset.from("0-0"),
                CONSUMER_GROUP
        );

        verify(container, times(2)).receive(
                any(Consumer.class),
                any(StreamOffset.class),
                any(StreamListener.class)
        );

        verify(container).start();
    }

    @Test
    void shouldContinueInitializationWhenConsumerGroupAlreadyExists() {
        // given
        String stream = "error-events";

        when(handler.getStream()).thenReturn(stream);

        RuntimeException exception = new RuntimeException(
                "BUSYGROUP Consumer Group name already exists"
        );

        doThrow(exception)
                .when(redisTemplate.opsForStream())
                .createGroup(
                        stream,
                        ReadOffset.from("0-0"),
                        CONSUMER_GROUP
                );

        // when
        assertThatCode(() -> initializer.initialize())
                .doesNotThrowAnyException();

        // then
        verify(container).receive(
                eq(Consumer.from(CONSUMER_GROUP, CONSUMER_NAME)),
                eq(StreamOffset.create(stream, ReadOffset.lastConsumed())),
                any(StreamListener.class)
        );

        verify(container).start();
    }

    @Test
    void shouldRecognizeConsumerGroupAlreadyExistsInNestedException() {
        // given
        String stream = "error-events";

        when(handler.getStream()).thenReturn(stream);

        RuntimeException exception = new RuntimeException(
                "Redis operation failed",
                new RuntimeException("BUSYGROUP Consumer Group name already exists")
        );

        doThrow(exception)
                .when(redisTemplate.opsForStream())
                .createGroup(
                        stream,
                        ReadOffset.from("0-0"),
                        CONSUMER_GROUP
                );

        // when
        assertThatCode(() -> initializer.initialize())
                .doesNotThrowAnyException();

        // then
        verify(container).receive(
                any(Consumer.class),
                any(StreamOffset.class),
                any(StreamListener.class)
        );

        verify(container).start();
    }

    @Test
    void shouldThrowExceptionWhenConsumerGroupCreationFails() {
        // given
        String stream = "error-events";

        when(handler.getStream()).thenReturn(stream);

        RuntimeException exception = new RuntimeException(
                "Redis connection failed"
        );

        doThrow(exception)
                .when(redisTemplate.opsForStream())
                .createGroup(
                        stream,
                        ReadOffset.from("0-0"),
                        CONSUMER_GROUP
                );

        // when / then
        assertThatThrownBy(() -> initializer.initialize())
                .isSameAs(exception);

        verifyNoInteractions(container);
    }

    @Test
    void shouldNotStartContainerWhenInitializationFails() {
        // given
        String stream = "error-events";

        when(handler.getStream()).thenReturn(stream);

        doThrow(new RuntimeException("Redis unavailable"))
                .when(redisTemplate.opsForStream())
                .createGroup(
                        stream,
                        ReadOffset.from("0-0"),
                        CONSUMER_GROUP
                );

        // when / then
        assertThatThrownBy(() -> initializer.initialize())
                .isInstanceOf(RuntimeException.class);

        verify(container, never()).start();
    }
}

