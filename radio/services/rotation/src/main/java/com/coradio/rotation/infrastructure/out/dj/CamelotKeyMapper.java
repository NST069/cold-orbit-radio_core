package com.coradio.rotation.infrastructure.out.dj;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;

@Component
public class CamelotKeyMapper {

    private static final Map<String, Integer> MAJOR_KEYS = Map.ofEntries(
            Map.entry("C", 8),
            Map.entry("G", 9),
            Map.entry("D", 10),
            Map.entry("A", 11),
            Map.entry("E", 12),
            Map.entry("B", 1),
            Map.entry("F#", 2),
            Map.entry("Gb", 2),
            Map.entry("C#", 3),
            Map.entry("Db", 3),
            Map.entry("G#", 4),
            Map.entry("Ab", 4),
            Map.entry("D#", 5),
            Map.entry("Eb", 5),
            Map.entry("A#", 6),
            Map.entry("Bb", 6),
            Map.entry("F", 7)
    );

    private static final Map<String, Integer> MINOR_KEYS = Map.ofEntries(
            Map.entry("A", 8),
            Map.entry("E", 9),
            Map.entry("B", 10),
            Map.entry("F#", 11),
            Map.entry("C#", 12),
            Map.entry("G#", 1),
            Map.entry("D#", 2),
            Map.entry("A#", 3),
            Map.entry("F", 4),
            Map.entry("C", 5),
            Map.entry("G", 6),
            Map.entry("D", 7)
    );

    CamelotKey toCamelotKey(String key, String scale) {
        if (key == null || scale == null) {
            return null;
        }

        String normalizedKey = key.trim();
        String normalizedScale = scale.trim().toLowerCase(Locale.ROOT);

        return switch (normalizedScale) {
            case "major" -> {
                Integer number = MAJOR_KEYS.get(normalizedKey);
                yield number == null ? null : new CamelotKey(number, true);
            }
            case "minor" -> {
                Integer number = MINOR_KEYS.get(normalizedKey);
                yield number == null ? null : new CamelotKey(number, false);
            }
            default -> null;
        };
    }

    record CamelotKey(int number, boolean major) {
    }
}
