package com.uxplima.jobs.domain;

import java.util.Objects;

public record Modifiers(double decay, AbuseGrade grade, double booster, double zone, double claim, double contract) {

    public static final Modifiers NONE = new Modifiers(1, AbuseGrade.FULL, 1, 1, 1, 1);

    public Modifiers {
        Objects.requireNonNull(grade, "grade");
        requireMultiplier(decay, "decay");
        requireMultiplier(booster, "booster");
        requireMultiplier(zone, "zone");
        requireMultiplier(claim, "claim");
        requireMultiplier(contract, "contract");
    }

    public double product() {
        return grade.multiplier() * decay * booster * zone * claim * contract;
    }

    public Modifiers withGrade(AbuseGrade replacement) {
        return new Modifiers(decay, replacement, booster, zone, claim, contract);
    }

    public Modifiers withBooster(double replacement) {
        return new Modifiers(decay, grade, replacement, zone, claim, contract);
    }

    public Modifiers withZone(double replacement) {
        return new Modifiers(decay, grade, booster, replacement, claim, contract);
    }

    private static void requireMultiplier(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("the " + name + " multiplier is zero or more, got: " + value);
        }
    }
}
