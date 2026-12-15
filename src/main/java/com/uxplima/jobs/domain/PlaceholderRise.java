package com.uxplima.jobs.domain;

import java.util.OptionalDouble;

public final class PlaceholderRise {

    private PlaceholderRise() {}

    public static OptionalDouble between(OptionalDouble before, double now, double maximumStep) {
        if (!Double.isFinite(now) || before.isEmpty()) {
            return OptionalDouble.empty();
        }
        double rise = now - before.getAsDouble();
        if (!(rise > 0)) {
            return OptionalDouble.empty();
        }
        double capped = Math.min(rise, maximumStep);
        return capped > 0 ? OptionalDouble.of(capped) : OptionalDouble.empty();
    }
}
