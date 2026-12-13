package com.coradio.tgfetch.application.service

import com.coradio.tgfetch.domain.enums.AnalysisStatus
import com.coradio.tgfetch.domain.enums.TrackFileStatus
import com.coradio.tgfetch.domain.model.AnalyzeTrackPayload
import com.coradio.tgfetch.domain.port.`in`.ScheduleTrackAnalysisUseCase
import com.coradio.tgfetch.domain.port.out.persistence.TrackFileRepositoryPort
import com.coradio.tgfetch.infrastructure.out.redis.config.AnalyzerRedisProperties
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class ScheduleTrackAnalysisService(
    private val trackFileRepository: TrackFileRepositoryPort,
    private val createOutboxEventService: CreateOutboxEventService,
    private val properties: AnalyzerRedisProperties
) : ScheduleTrackAnalysisUseCase {

    @Transactional(rollbackFor = [Exception::class])
    override fun execute(payload: AnalyzeTrackPayload) {
        val trackFile = trackFileRepository.findById(payload.trackFileId)
            ?: throw IllegalArgumentException(
                "Track file not found: ${payload.trackFileId}"
            )

        require(trackFile.status == TrackFileStatus.READY) {
            "Track file is not READY: ${payload.trackFileId}"
        }

        val updated = trackFileRepository.updateAnalysisStatus(
            payload.trackFileId,
            AnalysisStatus.PENDING,
            Instant.now()
        )

        check(updated == 1) {
            "Failed to schedule track analysis: ${payload.trackFileId}"
        }

        createOutboxEventService.execute(
            eventType = properties.request.eventType,
            destination = properties.request.stream,
            payload = payload
        )
    }
}
