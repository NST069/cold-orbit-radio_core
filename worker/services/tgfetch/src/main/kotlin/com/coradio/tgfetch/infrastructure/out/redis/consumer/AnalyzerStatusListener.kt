package com.coradio.tgfetch.infrastructure.out.redis.consumer

import com.coradio.tgfetch.domain.model.AnalysisStatusEvent
import com.coradio.tgfetch.domain.port.`in`.HandleAnalysisStatusUseCase
import com.coradio.tgfetch.infrastructure.out.redis.config.AnalyzerRedisProperties
import org.springframework.data.redis.connection.stream.MapRecord
import org.springframework.stereotype.Component
import tools.jackson.databind.ObjectMapper

@Component
class AnalyzerStatusListener(
    private val properties: AnalyzerRedisProperties,
    private val handleAnalysisStatusService: HandleAnalysisStatusUseCase,
    private val objectMapper: ObjectMapper,
) {

    fun onMessage(
        message: MapRecord<String, String, String>
    ) {
        val body = message.value

        if (body["type"] != properties.response.eventType) {
            return
        }

        val payload = body["payload"]
            ?: throw IllegalArgumentException("Missing payload")

        val event = objectMapper.readValue(
            payload,
            AnalysisStatusEvent::class.java
        )

        handleAnalysisStatusService.handle(event)
    }
}