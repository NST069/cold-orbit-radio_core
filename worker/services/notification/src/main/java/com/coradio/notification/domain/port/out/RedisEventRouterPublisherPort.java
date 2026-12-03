package com.coradio.notification.domain.port.out;

import org.springframework.data.redis.connection.stream.MapRecord;

public interface RedisEventRouterPublisherPort {

    boolean publish(String stream, MapRecord<String, String, String> message);
}
