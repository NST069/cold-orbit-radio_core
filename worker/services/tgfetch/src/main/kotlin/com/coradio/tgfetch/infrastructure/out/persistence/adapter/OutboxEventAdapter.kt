package com.coradio.tgfetch.infrastructure.out.persistence.adapter

import com.coradio.tgfetch.domain.model.OutboxEvent
import com.coradio.tgfetch.domain.port.out.persistence.OutboxRepositoryPort
import com.coradio.tgfetch.infrastructure.out.persistence.mapper.OutboxEventMapper
import com.coradio.tgfetch.infrastructure.out.persistence.repository.OutboxEventRepository
import org.springframework.stereotype.Component
import java.time.Instant
import java.util.UUID

@Component
class OutboxEventAdapter(
    private val outboxEventRepository: OutboxEventRepository,
): OutboxRepositoryPort {
    override fun save(event: OutboxEvent): OutboxEvent {
        val entity = OutboxEventMapper.toEntity(event)
        val savedEntity = outboxEventRepository.save(entity)
        return OutboxEventMapper.toDomain(savedEntity)
    }

    override fun findUnpublished(limit: Int): List<OutboxEvent> {
        return outboxEventRepository.findUnpublished(limit)
            .map { OutboxEventMapper.toDomain(it) }
    }

    override fun markPublished(id: UUID, publishedAt: Instant): Int {
        return outboxEventRepository.markPublished(id, publishedAt)
    }

    override fun deletePublishedBefore(cutoff: Instant): Int {
        return outboxEventRepository.deletePublishedBefore(cutoff)
    }
}