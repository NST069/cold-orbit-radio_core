package com.coradio.notification.application.service;

import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.domain.port.out.messaging.MailSenderPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProcessErrorEventServiceTest {

    @Mock
    private MailSenderPort mailSender;

    @InjectMocks
    private ProcessErrorEventService service;

    private UUID eventId;
    private ErrorEvent error;

    @BeforeEach
    void setUp() {
        eventId = UUID.randomUUID();
        error = mock(ErrorEvent.class);

        when(error.errorMessage())
                .thenReturn("Redis connection failed");
    }

    @Test
    void handle_shouldReturnTrue_whenEmailSentSuccessfully() {
        // Arrange
        when(mailSender.send(
                "",
                "Error from Cold Orbit Radio",
                "Redis connection failed"
        )).thenReturn(true);

        // Act
        boolean result = service.handle(eventId, error);

        // Assert
        assertTrue(result);

        verify(mailSender).send(
                "",
                "Error from Cold Orbit Radio",
                "Redis connection failed"
        );
    }

    @Test
    void handle_shouldReturnFalse_whenEmailSendingFails() {
        // Arrange
        when(mailSender.send(
                "",
                "Error from Cold Orbit Radio",
                "Redis connection failed"
        )).thenReturn(false);

        // Act
        boolean result = service.handle(eventId, error);

        // Assert
        assertFalse(result);

        verify(mailSender).send(
                "",
                "Error from Cold Orbit Radio",
                "Redis connection failed"
        );
    }
}
