package com.coradio.notification.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record ScrobbleTrackDto(
        @NotNull UUID trackId,
        @NotBlank String artist,
        @NotBlank String title,
        @NotBlank String album,
        @Positive long duration
) {
}
