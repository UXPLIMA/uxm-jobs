package com.uxplima.jobs.domain;

import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum BoosterCombination {
    HIGHEST("highest") {
        @Override
        public double combine(Collection<Double> multipliers) {
            double best = 1.0;
            for (Double multiplier : multipliers) {
                if (multiplier != null && Double.isFinite(multiplier) && multiplier > best) {
                    best = multiplier;
                }
            }
            return best;
        }
    },

    SUMMED("summed") {
        @Override
        public double combine(Collection<Double> multipliers) {
            double extra = 0;
            for (Double multiplier : multipliers) {
                if (multiplier != null && Double.isFinite(multiplier)) {
                    extra += multiplier - 1.0;
                }
            }
            return Math.max(0, 1.0 + extra);
        }
    };

    private final String id;

    BoosterCombination(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public abstract double combine(Collection<Double> multipliers);

    public static Optional<BoosterCombination> byId(String raw) {
        Objects.requireNonNull(raw, "raw");
        String wanted = raw.trim().toLowerCase(Locale.ROOT);
        for (BoosterCombination rule : values()) {
            if (rule.id.equals(wanted)) {
                return Optional.of(rule);
            }
        }
        return Optional.empty();
    }
}
