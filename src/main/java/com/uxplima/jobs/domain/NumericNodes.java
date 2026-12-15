package com.uxplima.jobs.domain;

import java.util.Collection;
import java.util.Objects;

public record NumericNodes(String prefix, double fallback, Pick pick) {

    public enum Pick {
        HIGHEST,
        LOWEST
    }

    public NumericNodes {
        Objects.requireNonNull(prefix, "prefix");
        Objects.requireNonNull(pick, "pick");
        if (prefix.isBlank()) {
            throw new IllegalArgumentException("a numeric node needs a prefix");
        }
        if (!Double.isFinite(fallback)) {
            throw new IllegalArgumentException("a fallback is a number, got: " + fallback);
        }
    }

    public double resolve(Collection<Double> held) {
        Objects.requireNonNull(held, "held");
        double best = fallback;
        for (Double candidate : held) {
            if (candidate == null || !Double.isFinite(candidate)) {
                continue;
            }
            boolean better = pick == Pick.HIGHEST ? candidate > best : candidate < best;
            if (better) {
                best = candidate;
            }
        }
        return best;
    }

    public int resolveCount(Collection<Double> held) {
        return (int) Math.floor(resolve(held));
    }
}
