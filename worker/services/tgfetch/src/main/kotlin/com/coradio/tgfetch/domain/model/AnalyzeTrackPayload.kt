package com.coradio.tgfetch.domain.model

import java.util.UUID

data class AnalyzeTrackPayload(
    val trackFileId: UUID,
    val storageKey: String,
    val audioHash: String
)