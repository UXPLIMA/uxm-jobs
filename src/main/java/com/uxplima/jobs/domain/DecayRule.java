package com.uxplima.jobs.domain;

public record DecayRule(
        boolean enabled, int threshold, double step, double floor, long recoveryMillis, int regionChunks) {

    public DecayRule {
        if (threshold < 0) {
            throw new IllegalArgumentException("a decay threshold is zero or more, got: " + threshold);
        }
        if (!Double.isFinite(step) || step < 0) {
            throw new IllegalArgumentException("a decay step is zero or more, got: " + step);
        }
        if (!(floor >= 0) || floor > 1) {
            throw new IllegalArgumentException("a decay floor sits between zero and one, got: " + floor);
        }
        if (recoveryMillis < 0) {
            throw new IllegalArgumentException("a recovery is zero or more, got: " + recoveryMillis);
        }
        if (regionChunks < 1) {
            throw new IllegalArgumentException("a region is one chunk or more, got: " + regionChunks);
        }
    }

    public static DecayRule off() {
        return new DecayRule(false, 0, 0, 1.0, 0, 1);
    }

    public double factorFor(int count) {
        if (!enabled || count <= threshold) {
            return 1.0;
        }
        double fallen = 1.0 - step * (count - threshold);
        return Math.max(floor, Math.min(1.0, fallen));
    }
}
