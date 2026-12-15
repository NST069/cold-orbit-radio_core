package com.coradio.tgfetch.application.service

import com.coradio.tgfetch.domain.model.valueobject.OutboxPublisherSummary
import com.coradio.tgfetch.domain.port.`in`.OutboxPublisherUseCase
import com.coradio.tgfetch.domain.port.out.persistence.OutboxRepositoryPort
import com.coradio.tgfetch.domain.port.out.redis.RedisStreamPublisherPort
import io.github.oshai.kotlinlogging.KotlinLogging.logger
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

@Service
class OutboxPublisherService(
    private val outboxRepository: OutboxRepositoryPort,
    private val redisStreamPublisher: RedisStreamPublisherPort
) : OutboxPublisherUseCase {

    private val log = logger {}
    private lateinit var summary: OutboxPublisherSummary

    override fun publish(): OutboxPublisherSummary {
        val startedAt = Instant.now()

        summary = OutboxPublisherSummary()

        val events = outboxRepository.findUnpublished(100)

        summary.found = events.count()

        events.forEach { event ->
            try {
                redisStreamPublisher.publish(event = event)

                val updated = outboxRepository.markPublished(
                    id = requireNotNull(event.id),
                    publishedAt = Instant.now()
                )

                if (updated != 1) {
                    log.warn { "Failed to mark outbox event ${event.eventId} as published" }
                    summary.failed++
                } else summary.published++

            } catch (ex: Exception) {
                log.error(ex) { "Failed to publish outbox event ${event.eventId}" }
                summary.failed++
            }
        }

        val duration = Duration.between(
            startedAt,
            Instant.now()
        )

        if (summary.found > 0)
            log.debug { "Outbox event publisher completed in ${duration.toMillis()}ms. Summary: $summary" }

        return summary
    }
}