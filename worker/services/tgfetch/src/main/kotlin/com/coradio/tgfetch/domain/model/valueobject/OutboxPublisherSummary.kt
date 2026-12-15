package com.coradio.tgfetch.domain.model.valueobject

data class OutboxPublisherSummary (
    var found: Int = 0,
    var published: Int = 0,
    var failed: Int = 0,
)