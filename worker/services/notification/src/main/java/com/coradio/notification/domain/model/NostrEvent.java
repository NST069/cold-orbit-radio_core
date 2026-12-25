package com.coradio.notification.domain.model;

import java.util.List;
import java.util.UUID;

public record NostrEvent(
        UUID postId,
        String type,
        int kind,
        String content,
        List<List<String>> tags
) {}
