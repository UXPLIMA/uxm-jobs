package com.uxplima.jobs.domain;

import java.util.Objects;

public record WorkCircumstance(
        String world,
        boolean creative,
        boolean spawnerSpawned,
        boolean artificiallySpawned,
        boolean hopperFed,
        boolean handFed,
        boolean fertilised,
        boolean bossMob,
        double damageShare,
        String vehicle,
        boolean generatorBlock) {

    public WorkCircumstance {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(vehicle, "vehicle");
        if (!Double.isFinite(damageShare)) {
            throw new IllegalArgumentException("a damage share is a number, got: " + damageShare);
        }
    }

    public static WorkCircumstance ordinary(String world) {
        return new WorkCircumstance(world, false, false, false, false, false, false, false, 1.0, "", false);
    }
}
