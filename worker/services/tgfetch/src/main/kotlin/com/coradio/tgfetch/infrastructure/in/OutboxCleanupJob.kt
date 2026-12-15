package com.coradio.tgfetch.infrastructure.`in`

import com.coradio.tgfetch.domain.port.out.persistence.OutboxRepositoryPort
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class OutboxCleanupJob (
    private val outboxRepository: OutboxRepositoryPort
) {
    private val log = KotlinLogging.logger {}

    @Scheduled(cron = "\${jobs.outbox-cleanup-cron}")
    fun execute() {
        val cutoff = Instant.now().minus(1, ChronoUnit.DAYS)
        val deleted = outboxRepository.deletePublishedBefore(cutoff)

        log.info { "Deleted $deleted published outbox events" }
    }
}