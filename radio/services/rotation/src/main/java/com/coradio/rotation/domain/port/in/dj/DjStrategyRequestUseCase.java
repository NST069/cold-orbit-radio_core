package com.coradio.rotation.domain.port.in.dj;

import com.coradio.rotation.domain.model.strategy.out.DjStrategyRequest;

public interface DjStrategyRequestUseCase {

    void requestStrategy(DjStrategyRequest request);
}
