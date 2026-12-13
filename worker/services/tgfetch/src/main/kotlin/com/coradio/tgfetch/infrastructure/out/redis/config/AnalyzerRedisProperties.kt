package com.coradio.tgfetch.infrastructure.out.redis.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "analyzer")
data class AnalyzerRedisProperties(
    val request: StreamProperties,
    val response: ConsumerStreamProperties
) {

    data class StreamProperties(
        val stream: String,
        val eventType: String
    )

    data class ConsumerStreamProperties(
        val stream: String,
        val eventType: String,
        val consumerGroup: String,
        val consumerName: String,
        val recovery: RecoveryProperties
    )

    data class RecoveryProperties(
        val enabled: Boolean,
        val fixedDelay: Duration,
        val minIdleTime: Duration,
        val batchSize: Long
    )
}