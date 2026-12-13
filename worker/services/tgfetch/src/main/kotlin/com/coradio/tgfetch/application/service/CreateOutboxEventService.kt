package com.coradio.tgfetch.application.service

import com.coradio.tgfetch.domain.model.OutboxEvent
import com.coradio.tgfetch.domain.port.out.persistence.OutboxRepositoryPort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import tools.jackson.databind.ObjectMapper
import java.time.Instant
import java.util.UUID

@Service
class CreateOutboxEventService(
    private val outboxRepository: OutboxRepositoryPort,
    private val objectMapper: ObjectMapper
) {

    @Transactional(rollbackFor = [Exception::class])
    fun execute(
        eventType: String,
        destination: String,
        payload: Any
    ): OutboxEvent {
        val event = OutboxEvent(
            eventId = UUID.randomUUID(),
            eventType = eventType,
            destination = destination,
            payload = objectMapper.writeValueAsString(payload),
            createdAt = Instant.now()
        )

        return outboxRepository.save(event)
    }
}