package com.coradio.notification.domain.model;

import com.coradio.notification.domain.enums.ScrobblerProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record ScrobbleTrack(
        @NotNull UUID trackId,
        @NotBlank ScrobblerProvider provider,
        @NotBlank String artist,
        @NotBlank String title,
        @NotBlank String album,
        @Positive long duration
) {
}
