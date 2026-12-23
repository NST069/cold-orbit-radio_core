package com.coradio.rotation.infrastructure.in.redis;

public interface RedisEventHandler {

    String eventType();

    void handle(RedisEventEnvelope event);
}
