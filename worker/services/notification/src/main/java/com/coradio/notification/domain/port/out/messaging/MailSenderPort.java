package com.coradio.notification.domain.port.out.messaging;

public interface MailSenderPort {

    boolean send(String to, String subject, String text);
}
