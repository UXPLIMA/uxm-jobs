package com.uxplima.jobs.domain;

import java.util.Objects;

public record AbuseGrade(double multiplier, Reason reason) {

    public enum Reason {
        NONE,
        CREATIVE,
        DISABLED_WORLD,
        FORBIDDEN_VEHICLE,
        FERTILISED,
        GENERATOR_BLOCK,
        DAMAGE_SHARE,
        SPAWNER,
        ARTIFICIAL_SPAWN,
        HOPPER_FED,
        HAND_FED
    }

    public static final AbuseGrade FULL = new AbuseGrade(1.0, Reason.NONE);

    public AbuseGrade {
        Objects.requireNonNull(reason, "reason");
        if (!Double.isFinite(multiplier) || multiplier < 0) {
            throw new IllegalArgumentException("a grade multiplier is zero or more, got: " + multiplier);
        }
    }

    public boolean pays() {
        return multiplier > 0;
    }
}
