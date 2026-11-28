package com.coradio.notification.domain.port.out;

public interface RedisStreamPendingCleanerPort {

    void cleanup(String stream, String group);
}
