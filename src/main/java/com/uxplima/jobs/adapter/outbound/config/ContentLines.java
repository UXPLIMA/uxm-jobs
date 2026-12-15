package com.uxplima.jobs.adapter.outbound.config;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class ContentLines {

    private static volatile Map<Locale, Map<String, String>> lines = Map.of();
    private static volatile Locale fallback = Locale.ENGLISH;

    private ContentLines() {}

    public static void use(Map<Locale, Map<String, String>> entries, Locale defaultLocale) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(defaultLocale, "defaultLocale");
        Map<Locale, Map<String, String>> copy = new LinkedHashMap<>();
        entries.forEach((locale, written) -> copy.put(locale, Map.copyOf(written)));
        lines = Map.copyOf(copy);
        fallback = defaultLocale;
    }

    static Optional<Map<String, String>> named(String written, String sharedTag) {
        if (!written.startsWith("@") || written.length() < 2) {
            return Optional.empty();
        }
        String path = written.substring(1);
        Map<String, String> byTag = new LinkedHashMap<>();
        lines.forEach((locale, entries) -> {
            String line = entries.get(path);
            if (line != null) {
                byTag.put(locale.toLanguageTag().toLowerCase(Locale.ROOT), line);
            }
        });
        if (byTag.isEmpty()) {
            return Optional.empty();
        }
        String shared = byTag.getOrDefault(
                fallback.toLanguageTag().toLowerCase(Locale.ROOT),
                byTag.getOrDefault("en", byTag.values().iterator().next()));
        byTag.put(sharedTag, shared);
        return Optional.of(Map.copyOf(byTag));
    }
}
