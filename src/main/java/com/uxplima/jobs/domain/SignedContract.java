package com.uxplima.jobs.domain;

import java.util.Objects;

public record SignedContract(
        String contractId,
        JobId job,
        long signedAtMillis,
        long expiresAtMillis,
        double points,
        double promotionGoal,
        long promotionDueMillis,
        boolean promotionSettled) {

    public SignedContract {
        Objects.requireNonNull(contractId, "contractId");
        Objects.requireNonNull(job, "job");
        if (!Double.isFinite(points) || points < 0) {
            throw new IllegalArgumentException("contract points are zero or more, got: " + points);
        }
        if (!Double.isFinite(promotionGoal) || promotionGoal < 0) {
            throw new IllegalArgumentException("a promotion goal is zero or more, got: " + promotionGoal);
        }
    }

    public static SignedContract signedNow(Contract contract, long nowMillis) {
        Objects.requireNonNull(contract, "contract");
        Contract.Promotion promotion = contract.promotion();
        return new SignedContract(
                contract.id(),
                contract.job(),
                nowMillis,
                nowMillis + contract.durationMillis(),
                0,
                promotion.goal(),
                promotion.applies() ? nowMillis + promotion.deadlineMillis() : 0,
                false);
    }

    public boolean isLive(long nowMillis) {
        return nowMillis < expiresAtMillis;
    }

    public boolean mayCancelAt(long nowMillis, long cooldownMillis) {
        return nowMillis - signedAtMillis >= cooldownMillis;
    }

    public SignedContract plus(double earned) {
        return new SignedContract(
                contractId,
                job,
                signedAtMillis,
                expiresAtMillis,
                Math.max(0, points + earned),
                promotionGoal,
                promotionDueMillis,
                promotionSettled);
    }

    public SignedContract promotionAnswered() {
        return new SignedContract(
                contractId, job, signedAtMillis, expiresAtMillis, points, promotionGoal, promotionDueMillis, true);
    }

    public boolean promotionOpen() {
        return promotionGoal > 0 && !promotionSettled;
    }

    public boolean promotionReached() {
        return promotionGoal > 0 && points >= promotionGoal;
    }

    public boolean promotionMissed(long nowMillis) {
        return promotionGoal > 0 && !promotionReached() && promotionDueMillis > 0 && nowMillis >= promotionDueMillis;
    }

    public double promotionProgress() {
        return promotionGoal > 0 ? Math.min(1.0, points / promotionGoal) : 1.0;
    }
}
