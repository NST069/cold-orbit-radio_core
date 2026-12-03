package com.coradio.notification.infrastructure.out.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MailSenderTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private NotificationMailSender mailSenderService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(
                mailSenderService,
                "from",
                "test@example.com"
        );
    }

    @Test
    void send_shouldReturnTrue_whenMessageSentSuccessfully() {
        // Arrange
        String to = "recipient@example.com";
        String subject = "Test subject";
        String text = "Test message";

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        // Act
        boolean result = mailSenderService.send(to, subject, text);

        // Assert
        assertTrue(result);

        verify(mailSender).send(captor.capture());

        SimpleMailMessage sentMessage = captor.getValue();

        assertEquals(to, sentMessage.getTo()[0]);
        assertEquals(subject, sentMessage.getSubject());
        assertEquals(text, sentMessage.getText());
        assertEquals("test@example.com", sentMessage.getFrom());
    }

    @Test
    void send_shouldReturnFalse_whenMailExceptionOccurs() {
        // Arrange
        doThrow(new MailSendException("Mail sending failed"))
                .when(mailSender)
                .send(any(SimpleMailMessage.class));

        // Act
        boolean result = mailSenderService.send(
                "recipient@example.com",
                "Test subject",
                "Test message"
        );

        // Assert
        assertFalse(result);

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
