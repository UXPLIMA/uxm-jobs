package com.uxplima.jobs.domain;

import java.util.Objects;

public record Payment(
        JobId job,
        String actionKey,
        Currency currency,
        double base,
        PlacedLedger.Verdict ledger,
        Modifiers modifiers,
        double bounded,
        double capFactor,
        double tax,
        double amount) {

    public Payment {
        Objects.requireNonNull(job, "job");
        Objects.requireNonNull(actionKey, "actionKey");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(modifiers, "modifiers");
    }

    public AbuseGrade grade() {
        return modifiers.grade();
    }

    public double decay() {
        return modifiers.decay();
    }

    public double booster() {
        return modifiers.booster();
    }

    public double zone() {
        return modifiers.zone();
    }

    public double claim() {
        return modifiers.claim();
    }

    public double contract() {
        return modifiers.contract();
    }

    public boolean isPaid() {
        return amount != 0;
    }

    public static Payment refused(JobId job, String actionKey, Currency currency, PlacedLedger.Verdict ledger) {
        return new Payment(job, actionKey, currency, 0, ledger, Modifiers.NONE, 0, 1, 0, 0);
    }

    public static Payment graded(JobId job, String actionKey, Currency currency, AbuseGrade grade) {
        return new Payment(
                job, actionKey, currency, 0, PlacedLedger.Verdict.PAY, Modifiers.NONE.withGrade(grade), 0, 1, 0, 0);
    }
}
