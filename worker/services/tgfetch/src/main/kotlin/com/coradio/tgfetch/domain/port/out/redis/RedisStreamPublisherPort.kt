package com.coradio.tgfetch.domain.port.out.redis

import com.coradio.tgfetch.domain.model.OutboxEvent
import org.springframework.data.redis.connection.stream.RecordId

interface RedisStreamPublisherPort {

    fun publish(event: OutboxEvent): RecordId?

}