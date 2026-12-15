package com.uxplima.jobs.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public record WorkEvent(
        UUID player,
        ActionType type,
        String target,
        @Nullable BlockRef block,
        double amount,
        int count,
        WorkCircumstance circumstance) {

    public WorkEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(circumstance, "circumstance");
        if (target.isBlank()) {
            throw new IllegalArgumentException("a work event names what it was aimed at");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("a work event covers some work, got an amount of: " + amount);
        }
        if (count < 1) {
            throw new IllegalArgumentException("a work event covers at least one thing, got: " + count);
        }
    }

    public WorkEvent(
            UUID player,
            ActionType type,
            String target,
            @Nullable BlockRef block,
            double amount,
            WorkCircumstance circumstance) {
        this(player, type, target, block, amount, 1, circumstance);
    }

    public WorkEvent times(int many) {
        return new WorkEvent(player, type, target, block, amount, many, circumstance);
    }

    public Optional<BlockRef> location() {
        return Optional.ofNullable(block);
    }

    public static WorkEvent of(UUID player, ActionType type, String target, WorkCircumstance circumstance) {
        return new WorkEvent(player, type, target, null, 1, circumstance);
    }

    public static WorkEvent at(
            UUID player, ActionType type, String target, BlockRef block, WorkCircumstance circumstance) {
        return new WorkEvent(player, type, target, Objects.requireNonNull(block, "block"), 1, circumstance);
    }

    public static WorkEvent ofAmount(
            UUID player, ActionType type, String target, double amount, WorkCircumstance circumstance) {
        return new WorkEvent(player, type, target, null, amount, circumstance);
    }
}
