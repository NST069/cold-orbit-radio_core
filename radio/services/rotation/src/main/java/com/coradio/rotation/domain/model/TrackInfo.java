package com.coradio.rotation.domain.model;

import java.util.UUID;

public record TrackInfo(
        UUID id,
        String artist,
        String title,
        String album,
        int duration,
        String storageKey,
        TrackAudioFeatures audioFeatures
) {
}
