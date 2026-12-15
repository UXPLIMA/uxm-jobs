package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Objects;

public record ZoneBlock(String zone, BlockRef block, String material, long restoreAtMillis) {

    public ZoneBlock {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(material, "material");
        material = material.trim().toLowerCase(Locale.ROOT);
        if (zone.isBlank()) {
            throw new IllegalArgumentException("a zone block names the zone that owns it");
        }
        if (material.isBlank()) {
            throw new IllegalArgumentException("a zone block names what goes back");
        }
    }

    public boolean isDue(long nowMillis) {
        return nowMillis >= restoreAtMillis;
    }
}
