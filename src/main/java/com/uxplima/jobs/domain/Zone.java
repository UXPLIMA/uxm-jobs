package com.uxplima.jobs.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Zone(
        String id,
        Map<String, String> names,
        Map<String, String> descriptions,
        String icon,
        Cuboid box,
        Map<Currency, Double> multipliers,
        List<String> requirements,
        Renewal renewal) {

    public Zone {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(box, "box");
        Objects.requireNonNull(renewal, "renewal");
        names = Map.copyOf(Objects.requireNonNull(names, "names"));
        descriptions = Map.copyOf(Objects.requireNonNull(descriptions, "descriptions"));
        multipliers = Map.copyOf(Objects.requireNonNull(multipliers, "multipliers"));
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        if (id.isBlank()) {
            throw new IllegalArgumentException("a zone has a name");
        }
        for (Map.Entry<Currency, Double> entry : multipliers.entrySet()) {
            double value = entry.getValue();
            if (!Double.isFinite(value) || value < 0) {
                throw new IllegalArgumentException(
                        "the " + entry.getKey().id() + " multiplier of " + id + " is zero or more, got: " + value);
            }
        }
    }

    public double multiplierOf(Currency currency) {
        return multipliers.getOrDefault(currency, 1.0);
    }

    public String nameIn(String languageTag) {
        Objects.requireNonNull(languageTag, "languageTag");
        return names.getOrDefault(languageTag.toLowerCase(java.util.Locale.ROOT), names.getOrDefault("", id));
    }
}
