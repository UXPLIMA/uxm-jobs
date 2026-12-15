package com.uxplima.jobs.domain;

import java.util.Objects;

public final class Wages {

    private Wages() {}

    public static Payment assess(
            Job job,
            PricedAction action,
            Currency currency,
            int level,
            PlacedLedger.Verdict ledger,
            Modifiers modifiers,
            IncomeCap cap,
            double earnedInWindow,
            double taxRate,
            Variables variables) {
        return assess(job, action, currency, level, ledger, modifiers, cap, earnedInWindow, taxRate, variables, 1);
    }

    public static Payment assess(
            Job job,
            PricedAction action,
            Currency currency,
            int level,
            PlacedLedger.Verdict ledger,
            Modifiers modifiers,
            IncomeCap cap,
            double earnedInWindow,
            double taxRate,
            Variables variables,
            double count) {
        Objects.requireNonNull(job, "job");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(modifiers, "modifiers");
        Objects.requireNonNull(cap, "cap");
        Objects.requireNonNull(variables, "variables");
        if (!Double.isFinite(count) || count < 1) {
            throw new IllegalArgumentException("one piece of work covers at least one thing, got: " + count);
        }

        if (!ledger.pays()) {
            return Payment.refused(job.id(), action.key(), currency, ledger);
        }
        if (!modifiers.grade().pays()) {
            return Payment.graded(job.id(), action.key(), currency, modifiers.grade());
        }
        if (!action.appliesAt(level)) {
            return Payment.refused(job.id(), action.key(), currency, PlacedLedger.Verdict.PAY);
        }
        Formula wage = action.wage(currency).orElse(null);
        if (wage == null) {
            return Payment.refused(job.id(), action.key(), currency, PlacedLedger.Verdict.PAY);
        }

        double base = wage.evaluate(levelled(action, level, variables));
        double raw = base * modifiers.product();
        double bounded = job.boundsOf(currency).clamp(raw) * count;
        double granted = bounded > 0 ? cap.granted(earnedInWindow, bounded) : bounded;
        double capFactor = bounded > 0 ? granted / bounded : 1.0;
        double tax = bounded > 0 ? Math.max(0, Math.min(1, taxRate)) : 0;
        double amount = granted * (1 - tax);

        return new Payment(job.id(), action.key(), currency, base, ledger, modifiers, bounded, capFactor, tax, amount);
    }

    private static Variables levelled(PricedAction action, int level, Variables variables) {
        int payLevel = action.payLevel(level);
        return Variables.of(java.util.Map.of(
                        "level", (double) payLevel,
                        "raw_level", (double) level,
                        "from_level", (double) action.fromLevel()))
                .orElse(variables);
    }
}
