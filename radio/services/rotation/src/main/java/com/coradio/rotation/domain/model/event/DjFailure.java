package com.coradio.rotation.domain.model.event;

public record DjFailure(
        String type,
        String code,
        String message
) {
}
