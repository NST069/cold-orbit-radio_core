package com.coradio.notification.domain.model;
import java.util.List;

public record NostrPost(
        int kind,
        String content,
        List<List<String>> tags
) {
}
