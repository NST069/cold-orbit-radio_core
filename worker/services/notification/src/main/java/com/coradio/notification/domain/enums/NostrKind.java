package com.coradio.notification.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NostrKind {

    TEXT_NOTE_KIND(1);

    private final int value;
}
