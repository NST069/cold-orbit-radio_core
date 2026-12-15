package com.coradio.tgfetch.domain.port.`in`

import com.coradio.tgfetch.domain.model.valueobject.OutboxPublisherSummary

interface OutboxPublisherUseCase {

    fun publish(): OutboxPublisherSummary
}