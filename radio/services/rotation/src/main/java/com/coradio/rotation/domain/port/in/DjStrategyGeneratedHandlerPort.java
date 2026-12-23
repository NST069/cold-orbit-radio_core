package com.coradio.rotation.domain.port.in;

import com.coradio.rotation.domain.model.strategy.in.DjStrategyGeneratedEvent;

public interface DjStrategyGeneratedHandlerPort {

    void handle(DjStrategyGeneratedEvent event);
}
