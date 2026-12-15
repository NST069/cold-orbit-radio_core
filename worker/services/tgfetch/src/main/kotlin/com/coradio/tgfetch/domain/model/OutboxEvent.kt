package com.coradio.tgfetch.domain.model

import java.time.Instant
import java.util.UUID

data class OutboxEvent(
    val id: UUID? = null,
    val eventId: UUID,
    val eventType: String,
    val destination: String,
    val payload: String,
    val createdAt: Instant,
    val expiresAt: Instant? = null,
    val publishedAt: Instant? = null
)
