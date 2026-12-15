package com.coradio.tgfetch.infrastructure.`in`

import com.coradio.tgfetch.domain.port.`in`.OutboxPublisherUseCase
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service

@Service
class OutboxPublisherJob(
    val outboxPublisherService: OutboxPublisherUseCase
) {

    @Scheduled(fixedDelayString = "\${jobs.outbox-publisher-fixed}")
    fun execute(){
       outboxPublisherService.publish()
    }

}