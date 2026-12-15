package com.coradio.tgfetch.infrastructure.out.redis.publisher

import com.coradio.tgfetch.domain.model.OutboxEvent
import com.coradio.tgfetch.domain.port.out.redis.RedisStreamPublisherPort
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.connection.stream.RecordId
import org.springframework.data.redis.connection.stream.StreamRecords
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component

@Component
class RedisStreamPublisherAdapter(
    private val redisTemplate: StringRedisTemplate
) : RedisStreamPublisherPort {

    override fun publish(event: OutboxEvent): RecordId? {
        val record: MapRecord<String, String, String> =
            StreamRecords.mapBacked<String, String, String>(
                mapOf(
                    "eventId" to event.eventId.toString(),
                    "type" to event.eventType,
                    "createdAt" to event.createdAt.epochSecond.toString(),
                    "expiresAt" to (event.expiresAt?.epochSecond?.toString() ?: "-1"),
                    "payload" to event.payload
                )
            ).withStreamKey(event.destination)

        return redisTemplate.opsForStream<String, String>()
            .add(record)
    }
}