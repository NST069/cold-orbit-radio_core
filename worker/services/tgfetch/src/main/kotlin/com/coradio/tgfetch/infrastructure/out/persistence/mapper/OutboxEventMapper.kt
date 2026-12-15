package com.coradio.tgfetch.infrastructure.out.persistence.mapper

import com.coradio.tgfetch.domain.model.OutboxEvent
import com.coradio.tgfetch.infrastructure.out.persistence.entity.OutboxEventEntity

object OutboxEventMapper {

    fun toDomain(outboxEventEntity: OutboxEventEntity): OutboxEvent =
        OutboxEvent(
            id = outboxEventEntity.id,
            eventId = outboxEventEntity.eventId,
            eventType = outboxEventEntity.eventType,
            destination = outboxEventEntity.destination,
            payload = outboxEventEntity.payload,
            createdAt = outboxEventEntity.createdAt,
            expiresAt = outboxEventEntity.expiresAt,
            publishedAt = outboxEventEntity.publishedAt
        )

    fun toEntity(outboxEvent: OutboxEvent): OutboxEventEntity =
        OutboxEventEntity(
            id = outboxEvent.id,
            eventId = outboxEvent.eventId,
            eventType = outboxEvent.eventType,
            destination = outboxEvent.destination,
            payload = outboxEvent.payload,
            createdAt = outboxEvent.createdAt,
            expiresAt = outboxEvent.expiresAt,
            publishedAt = outboxEvent.publishedAt
        )
}
