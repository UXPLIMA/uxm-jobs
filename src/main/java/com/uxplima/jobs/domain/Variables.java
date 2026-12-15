package com.uxplima.jobs.domain;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

@FunctionalInterface
public interface Variables {

    OptionalDouble valueOf(String name);

    Variables NONE = name -> OptionalDouble.empty();

    static Variables of(Map<String, Double> values) {
        Objects.requireNonNull(values, "values");
        Map<String, Double> copy = Map.copyOf(values);
        return name -> {
            Double value = copy.get(name);
            return value == null ? OptionalDouble.empty() : OptionalDouble.of(value);
        };
    }

    default Variables orElse(Variables fallback) {
        Objects.requireNonNull(fallback, "fallback");
        return name -> {
            OptionalDouble mine = valueOf(name);
            return mine.isPresent() ? mine : fallback.valueOf(name);
        };
    }
}
