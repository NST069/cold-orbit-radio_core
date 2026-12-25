package com.coradio.rotation.domain.port.in.dj;

import com.coradio.rotation.domain.model.strategy.in.DjStrategyStartedEvent;

public interface DjStrategyStartedUseCase {

    void publish(DjStrategyStartedEvent event);
}
