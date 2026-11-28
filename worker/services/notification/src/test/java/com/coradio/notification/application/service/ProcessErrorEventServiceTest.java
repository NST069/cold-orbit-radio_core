package com.coradio.notification.application.service;

import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.domain.port.out.messaging.MailSenderPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class ProcessErrorEventServiceTest {

    @Mock
    private MailSenderPort mailSender;

    @InjectMocks
    private ProcessErrorEventService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "sendTo", "test@example.com");
    }

    @Test
    void shouldSendEmailWhenSendEmailIsTrue() {
        // given
        UUID eventId = UUID.randomUUID();
        ErrorEvent error = new ErrorEvent(
                "Test error",
                true
        );

        when(mailSender.send(
                "test@example.com",
                "Error from Cold Orbit Radio",
                "Test error"
        )).thenReturn(true);

        // when
        boolean result = service.handle(eventId, error);

        // then
        assertThat(result).isTrue();

        verify(mailSender).send(
                "test@example.com",
                "Error from Cold Orbit Radio",
                "Test error"
        );
    }

    @Test
    void shouldReturnFalseWhenEmailSendingFails() {
        // given
        UUID eventId = UUID.randomUUID();
        ErrorEvent error = new ErrorEvent(
                "Test error",
                true
        );

        when(mailSender.send(
                "test@example.com",
                "Error from Cold Orbit Radio",
                "Test error"
        )).thenReturn(false);

        // when
        boolean result = service.handle(eventId, error);

        // then
        assertThat(result).isFalse();

        verify(mailSender).send(
                "test@example.com",
                "Error from Cold Orbit Radio",
                "Test error"
        );
    }

    @Test
    void shouldNotSendEmailWhenSendEmailIsFalse() {
        // given
        UUID eventId = UUID.randomUUID();
        ErrorEvent error = new ErrorEvent(
                "Test error",
                false
        );

        // when
        boolean result = service.handle(eventId, error);

        // then
        assertThat(result).isTrue();

        verifyNoInteractions(mailSender);
    }
}

