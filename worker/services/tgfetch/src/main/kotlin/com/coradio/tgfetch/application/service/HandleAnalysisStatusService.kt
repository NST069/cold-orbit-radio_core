package com.coradio.tgfetch.application.service

import com.coradio.tgfetch.domain.model.AnalysisStatusEvent
import com.coradio.tgfetch.domain.port.`in`.HandleAnalysisStatusUseCase
import com.coradio.tgfetch.domain.port.out.persistence.TrackFileRepositoryPort
import io.github.oshai.kotlinlogging.KotlinLogging.logger
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class HandleAnalysisStatusService(
    private val trackFileRepository: TrackFileRepositoryPort
): HandleAnalysisStatusUseCase {

    private val log = logger {}

    @Transactional
    override fun handle(event: AnalysisStatusEvent) {
        log.debug { "Got AnalysisStatus event: $event" }
        trackFileRepository.updateAnalysisStatus(event.trackFileId, event.status, Instant.now())
    }
}