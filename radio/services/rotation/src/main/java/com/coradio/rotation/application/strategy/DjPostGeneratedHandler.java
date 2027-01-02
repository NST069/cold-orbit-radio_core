package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.enums.DjRequestStatus;
import com.coradio.rotation.domain.enums.DjRequestType;
import com.coradio.rotation.domain.model.event.DjPostGeneratedEvent;
import com.coradio.rotation.domain.port.in.DjPostGeneratedHandlerPort;
import com.coradio.rotation.domain.port.out.persistence.DjRequestRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class DjPostGeneratedHandler implements DjPostGeneratedHandlerPort {

    private final DjRequestRepositoryPort djRequestRepository;

    @Override
    @Transactional
    public void handle(DjPostGeneratedEvent event) {
        int updated = djRequestRepository.completeRequest(
                event.requestId(),
                DjRequestType.POST,
                DjRequestStatus.WAITING_RESPONSE,
                DjRequestStatus.SUCCEEDED,
                null,
                null,
                null,
                Instant.now()
        );

        if (updated == 0) {
            log.warn("DJ post response ignored: requestId={}, request not waiting for response", event.requestId());
            return;
        }

        log.info("DJ post generated: requestId={}", event.requestId());
    }

}
