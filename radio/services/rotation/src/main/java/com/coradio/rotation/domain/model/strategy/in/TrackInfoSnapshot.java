package com.coradio.rotation.domain.model.strategy.in;

import java.util.UUID;

public record TrackInfoSnapshot(
        UUID trackId,
        String artist,
        String title,
        String album
) {
}
