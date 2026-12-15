package com.coradio.tgfetch.infrastructure.out.redis.consumer

import com.coradio.tgfetch.infrastructure.out.redis.config.AnalyzerRedisProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.data.domain.Range
import org.springframework.data.redis.connection.stream.RecordId
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(
    prefix = "analyzer.response.recovery",
    name = ["enabled"],
    havingValue = "true",
    matchIfMissing = false
)
class AnalyzerPendingRecovery(
    private val redisTemplate: StringRedisTemplate,
    private val consumer: AnalyzerStreamConsumer,
    private val properties: AnalyzerRedisProperties
) {

    private val logger = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedDelayString = "\${analyzer.response.recovery.fixed-delay}")
    fun recover() {
        val response = properties.response
        val recovery = response.recovery

        val pending = redisTemplate.opsForStream<String, String>()
            .pending(
                response.stream,
                response.consumerGroup,
                Range.unbounded<String>(),
                recovery.batchSize,
                recovery.minIdleTime
            )

        val recordIds: Array<RecordId> = pending
            .map { it.id }
            .toList()
            .toTypedArray()

        if (recordIds.isEmpty()) return

        val claimed = redisTemplate.opsForStream<String, String>()
            .claim(
                response.stream,
                response.consumerGroup,
                response.consumerName,
                recovery.minIdleTime,
                *recordIds
            )

        claimed.forEach { message ->
            try {
                consumer.process(message)
            } catch (exception: Exception) {
                logger.error(
                    "Failed to recover message: ${message.id}",
                    exception
                )
            }
        }
    }
}