package com.coradio.notification.application.service;

import com.coradio.notification.domain.model.ErrorEvent;
import com.coradio.notification.domain.port.out.messaging.MailSenderPort;
import com.coradio.notification.domain.port.in.ProcessErrorEventUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProcessErrorEventService implements ProcessErrorEventUseCase {

    @Value("${notification.mail.sendTo}")
    private String sendTo;

    private final MailSenderPort mailSender;

    @Override
    public boolean handle(UUID eventId, ErrorEvent error) {
        log.info("Received error event: {}", error.errorMessage());
        if (error.sendEmail())
            return mailSender.send(sendTo, "Error from Cold Orbit Radio", error.errorMessage());
        else return true;
    }
}
