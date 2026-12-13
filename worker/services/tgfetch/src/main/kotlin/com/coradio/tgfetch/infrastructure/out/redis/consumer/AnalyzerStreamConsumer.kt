package com.coradio.tgfetch.infrastructure.out.redis.consumer

import com.coradio.tgfetch.infrastructure.out.redis.config.AnalyzerRedisProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.stream.StreamListener
import org.springframework.stereotype.Component

@Component
class AnalyzerStreamConsumer(
    private val listener: AnalyzerStatusListener,
    private val redisTemplate: StringRedisTemplate,
    private val properties: AnalyzerRedisProperties
) : StreamListener<String, MapRecord<String, String, String>> {

    private val log = KotlinLogging.logger {}

    override fun onMessage(
        message: MapRecord<String, String, String>
    ) {
        process(message)
    }

    fun process(message: MapRecord<String, String, String>) {
        try {
            listener.onMessage(message)

            redisTemplate.opsForStream<String, String>()
                .acknowledge(
                    properties.response.stream,
                    properties.response.consumerGroup,
                    message.id
                )

            redisTemplate.opsForStream<String, String>()
                .delete(
                    properties.response.stream,
                    message.id
                )
        } catch (exception: Exception) {
            log.error{"Error processing message ${message.id}: ${exception.message}"}
            throw exception
        }
    }
}