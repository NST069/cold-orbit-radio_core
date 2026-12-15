package com.coradio.tgfetch.infrastructure.out.persistence.repository

import com.coradio.tgfetch.infrastructure.out.persistence.entity.OutboxEventEntity
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Repository
interface OutboxEventRepository : JpaRepository<OutboxEventEntity, UUID> {

    @Query(
        """
            SELECT e
            FROM OutboxEventEntity e
            WHERE e.publishedAt IS NULL
            ORDER BY e.createdAt ASC
        """
    )
    fun findUnpublished(pageable: Pageable): List<OutboxEventEntity>

    @Modifying
    @Transactional
    @Query(
        """
            UPDATE OutboxEventEntity e
            SET e.publishedAt = :publishedAt
            WHERE e.id = :id
              AND e.publishedAt IS NULL
        """
    )
    fun markPublished(
        id: UUID,
        publishedAt: Instant
    ): Int

    fun findUnpublished(limit: Int): List<OutboxEventEntity> =
        findUnpublished(PageRequest.of(0, limit))

    @Modifying
    @Transactional
    @Query(
        value = """
        DELETE FROM tgfetch_outbox
        WHERE published_at < :cutoff
    """,
        nativeQuery = true
    )
    fun deletePublishedBefore(cutoff: Instant): Int
}
