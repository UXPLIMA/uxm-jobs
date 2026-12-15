package com.uxplima.jobs.domain;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record Renewal(Set<String> materials, String fallbackMaterial, long resetMillis, boolean drops) {

    public static final Renewal NONE = new Renewal(Set.of(), "", 0, true);

    public Renewal {
        Objects.requireNonNull(fallbackMaterial, "fallbackMaterial");
        Objects.requireNonNull(materials, "materials");
        Set<String> lowered = new LinkedHashSet<>();
        for (String material : materials) {
            lowered.add(Objects.requireNonNull(material, "material").trim().toLowerCase(Locale.ROOT));
        }
        materials = Set.copyOf(lowered);
        fallbackMaterial = fallbackMaterial.trim().toLowerCase(Locale.ROOT);
        if (resetMillis < 0) {
            throw new IllegalArgumentException("a reset time is zero or more, got: " + resetMillis);
        }
        if (!materials.isEmpty() && resetMillis == 0) {
            throw new IllegalArgumentException("a renewable block list needs a reset time above zero");
        }
    }

    public boolean renews(String material) {
        Objects.requireNonNull(material, "material");
        return materials.contains(material.trim().toLowerCase(Locale.ROOT));
    }

    public boolean isActive() {
        return !materials.isEmpty();
    }

    public String placeholderMaterial() {
        return fallbackMaterial.isEmpty() ? "air" : fallbackMaterial;
    }
}
