package com.coradio.rotation.infrastructure.out.persistense.mapper;

import com.coradio.rotation.domain.model.event.OutboxEvent;
import com.coradio.rotation.infrastructure.out.persistense.entity.OutboxEntity;
import org.springframework.stereotype.Component;

@Component
public class OutboxMapper {

    public OutboxEntity toEntity(OutboxEvent event) {
        return OutboxEntity.builder()
                .id(event.id())
                .eventId(event.eventId())
                .eventType(event.eventType())
                .destination(event.destination())
                .payload(event.payload())
                .eventCreatedAt(event.eventCreatedAt())
                .eventExpiresAt(event.eventExpiresAt())
                .createdAt(event.createdAt())
                .publishedAt(event.publishedAt())
                .build();
    }

    public OutboxEvent toDomain(OutboxEntity entity) {
        return new OutboxEvent(
                entity.getId(),
                entity.getEventId(),
                entity.getEventType(),
                entity.getDestination(),
                entity.getPayload(),
                entity.getEventCreatedAt(),
                entity.getEventExpiresAt(),
                entity.getCreatedAt(),
                entity.getPublishedAt()
        );
    }
}
