package com.coradio.rotation.domain.model.strategy.out;

import java.util.UUID;

public record CurrentDjStrategy(
        UUID strategyId,
        int tracksRemaining
) {
}
