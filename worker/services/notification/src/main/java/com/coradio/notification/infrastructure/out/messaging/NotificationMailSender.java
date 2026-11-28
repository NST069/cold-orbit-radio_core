package com.coradio.notification.infrastructure.out.messaging;

import com.coradio.notification.domain.port.out.messaging.MailSenderPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationMailSender implements MailSenderPort {

    @Value("${spring.mail.username}")
    private String from;

    private final JavaMailSender mailSender;

    public boolean send(String to, String subject, String text) {
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setTo(to);
            mailMessage.setSubject(subject);
            mailMessage.setText(text);
            mailMessage.setFrom(from);

            mailSender.send(mailMessage);
            log.debug("Message sent");

            return true;
        } catch (MailException e) {
            log.error("Failed to send email", e);
            return false;
        }
    }
}
