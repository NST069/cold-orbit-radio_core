package com.coradio.tgfetch.domain.port.out.persistence

import com.coradio.tgfetch.domain.model.OutboxEvent
import java.time.Instant
import java.util.UUID

interface OutboxRepositoryPort {

    fun save(event: OutboxEvent): OutboxEvent

    fun findUnpublished(limit: Int): List<OutboxEvent>

    fun markPublished(id: UUID, publishedAt: Instant): Int

    fun deletePublishedBefore(cutoff: Instant): Int
}