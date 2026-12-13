package com.coradio.tgfetch.infrastructure.out.redis.consumer

import com.coradio.tgfetch.infrastructure.out.redis.config.AnalyzerRedisProperties
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.redis.connection.stream.ReadOffset
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Component

@Component
class AnalyzerStreamInitializer(
    private val redisTemplate: StringRedisTemplate,
    private val properties: AnalyzerRedisProperties
) {
    private val log = KotlinLogging.logger {}

    fun initialize() {
        createConsumerGroup()

    }

    private fun createConsumerGroup(){
        try {
            redisTemplate.opsForStream<String, String>()
                .createGroup(
                    properties.response.stream,
                    ReadOffset.from("0-0"),
                    properties.response.consumerGroup
                )
            log.info{"Created Redis consumer group ${properties.response.consumerGroup} for stream ${properties.response.stream}"}

        } catch (e: Exception) {
            if (isGroupAlreadyExists(e)) {
                log.debug{"Redis consumer group ${properties.response.consumerGroup} already exists for stream ${properties.response.stream}"}
                return
            }

            throw e
        }
    }

    private fun isGroupAlreadyExists(exception: Exception?): Boolean {
        var current: Throwable? = exception

        while (current != null) {
            if (current.message != null && current.message!!.contains("BUSYGROUP")) {
                return true
            }

            current = current.cause
        }

        return false
    }
}