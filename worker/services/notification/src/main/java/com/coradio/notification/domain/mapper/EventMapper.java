package com.coradio.notification.domain.mapper;

import com.coradio.notification.domain.enums.EventType;
import com.coradio.notification.domain.model.StreamEvent;
import java.util.List;

public interface EventMapper {

    EventType supports();

    List<StreamEvent> map(StreamEvent event);
}
