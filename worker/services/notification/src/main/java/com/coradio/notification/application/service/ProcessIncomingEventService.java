package com.coradio.notification.application.service;

import com.coradio.notification.domain.mapper.EventMapperRegistry;
import com.coradio.notification.domain.model.StreamEvent;
import com.coradio.notification.domain.port.in.ProcessIncomingEventUseCase;
import com.coradio.notification.domain.validator.EventStreamResolver;
import com.coradio.notification.domain.validator.IncomingEventValidatorRegistry;
import com.coradio.notification.infrastructure.out.redis.RedisEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ProcessIncomingEventService implements ProcessIncomingEventUseCase {

    private final IncomingEventValidatorRegistry validatorRegistry;
    private final EventMapperRegistry eventMapperRegistry;
    private final RedisEventPublisher publisher;
    private final EventStreamResolver streamResolver;

    @Override
    public boolean route(StreamEvent event) {
        try {
            log.debug("Incoming event {}, id={}", event.eventType(), event.eventId());

            validatorRegistry.get(event.eventType())
                    .validate(event.payload());

            List<StreamEvent> mappedEvents = eventMapperRegistry.map(event);

            for (StreamEvent mappedEvent : mappedEvents) {
                List<String> targetStreams = streamResolver.resolve(mappedEvent.eventType());
                for(String targetStream: targetStreams) {
                    publisher.publishToStream(targetStream, mappedEvent);
                    log.debug("Routing event to {}, parentId={}, eventId={}, eventType={}", targetStream, event.eventId(), mappedEvent.eventId(), mappedEvent.eventType());
                }
            }

            return true;
        } catch (Exception e) {
            log.error("Error routing event: type={}, eventId={}", event.eventType(), event.eventId(), e);
            return false;
        }
    }

}
