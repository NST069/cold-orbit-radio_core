package com.coradio.notification.domain.mapper;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.StreamEvent;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class EventMapperRegistry {

    private final Map<EventType, EventMapper> mappers;

    public EventMapperRegistry(List<EventMapper> mapperList) {
        this.mappers = mapperList.stream()
                .collect(Collectors.toUnmodifiableMap(
                        EventMapper::supports,
                        Function.identity()
                ));
    }

    public List<StreamEvent> map(StreamEvent event) {
        EventMapper mapper = mappers.get(event.eventType());

        if (mapper == null) {
            return List.of(event);
        }

        return mapper.map(event);
    }
}
