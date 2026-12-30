package com.coradio.rotation.application.strategy;

import com.coradio.rotation.domain.model.strategy.DjStrategy;
import com.coradio.rotation.domain.model.strategy.in.GeneratedDjStrategy;
import org.springframework.stereotype.Component;
import java.time.Instant;

@Component
public class DjStrategyGeneratedMapper {

    public DjStrategy toDomain(GeneratedDjStrategy generated) {
        Instant now = Instant.now();

        return new DjStrategy(
                generated.strategyId(),
                generated.name(),
                generated.description(),
                generated.mood(),
                generated.validForTracks(),
                generated.validForTracks(),
                generated.filters(),
                null,
                now
        );
    }
}
