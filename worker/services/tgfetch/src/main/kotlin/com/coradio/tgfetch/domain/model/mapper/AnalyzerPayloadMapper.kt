package com.coradio.tgfetch.domain.model.mapper

import com.coradio.tgfetch.domain.model.AnalysisStatusEvent
import com.coradio.tgfetch.domain.model.AnalyzeTrackPayload
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper
import kotlin.jvm.java

@Component
class AnalyzerPayloadMapper(
    private val objectMapper: ObjectMapper
) {

    fun serialize(payload: AnalyzeTrackPayload): String =
        objectMapper.writeValueAsString(payload)

    fun deserialize(payload: String): AnalysisStatusEvent =
        objectMapper.readValue(payload, AnalysisStatusEvent::class.java)
}