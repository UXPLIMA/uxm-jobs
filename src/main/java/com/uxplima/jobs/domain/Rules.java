package com.uxplima.jobs.domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

public record Rules(
        SlotRule slots,
        PlacedLedger ledger,
        DecayRule decay,
        Protections protections,
        Map<Currency, IncomeCap> caps,
        BoosterCombination boosters,
        boolean taxEnabled,
        double taxRate,
        String taxNode,
        String taxBypassNode,
        double foreignClaimMultiplier,
        double ownClaimMultiplier,
        long rejoinCooldownMillis,
        double keepOnReturn,
        long incomeWindowMillis,
        ProgressAlerts progressAlerts) {

    public Rules {
        Objects.requireNonNull(slots, "slots");
        Objects.requireNonNull(ledger, "ledger");
        Objects.requireNonNull(decay, "decay");
        Objects.requireNonNull(protections, "protections");
        Objects.requireNonNull(boosters, "boosters");
        Objects.requireNonNull(taxNode, "taxNode");
        Objects.requireNonNull(taxBypassNode, "taxBypassNode");
        caps = Map.copyOf(Objects.requireNonNull(caps, "caps"));
        Objects.requireNonNull(progressAlerts, "progressAlerts");
        if (!(taxRate >= 0) || taxRate > 1) {
            throw new IllegalArgumentException("a tax rate sits between zero and one, got: " + taxRate);
        }
        if (!(foreignClaimMultiplier >= 0) || !Double.isFinite(foreignClaimMultiplier)) {
            throw new IllegalArgumentException("a claim multiplier is zero or more, got: " + foreignClaimMultiplier);
        }
        if (!(ownClaimMultiplier >= 0) || !Double.isFinite(ownClaimMultiplier)) {
            throw new IllegalArgumentException("a claim multiplier is zero or more, got: " + ownClaimMultiplier);
        }
        if (rejoinCooldownMillis < 0) {
            throw new IllegalArgumentException("a rejoin cooldown is zero or more, got: " + rejoinCooldownMillis);
        }
        if (!(keepOnReturn >= 0) || keepOnReturn > 1) {
            throw new IllegalArgumentException("keep-on-return sits between zero and one, got: " + keepOnReturn);
        }
        if (incomeWindowMillis <= 0) {
            throw new IllegalArgumentException("an income window is longer than nothing, got: " + incomeWindowMillis);
        }
    }

    public IncomeCap capOf(Currency currency) {
        return caps.getOrDefault(currency, IncomeCap.NONE);
    }

    public double claimMultiplier(boolean insideAClaim, boolean ownsIt) {
        if (!insideAClaim) {
            return 1.0;
        }
        return ownsIt ? ownClaimMultiplier : foreignClaimMultiplier;
    }

    public static Rules defaults() {
        Map<Currency, IncomeCap> caps = new EnumMap<>(Currency.class);
        caps.put(Currency.MONEY, new IncomeCap(25_000, 1.0));
        caps.put(Currency.EXPERIENCE, new IncomeCap(20_000, 2.0));
        caps.put(Currency.POINTS, new IncomeCap(2_000, 1.0));
        return new Rules(
                new SlotRule(new NumericNodes("uxmjobs.slots.", 3, NumericNodes.Pick.HIGHEST)),
                new PlacedLedger(true, 14L * 24 * 60 * 60 * 1000),
                new DecayRule(true, 64, 0.01, 0.25, 10L * 60 * 1000, 4),
                new Protections(
                        0.1,
                        0.1,
                        0.2,
                        1.25,
                        java.util.Set.of("stone", "cobblestone", "basalt", "obsidian"),
                        false,
                        false,
                        java.util.Set.of("minecart", "boat", "chest_boat"),
                        java.util.Set.of(),
                        0.5),
                caps,
                BoosterCombination.HIGHEST,
                false,
                0.05,
                "uxmjobs.tax.",
                "uxmjobs.tax.bypass",
                0.0,
                1.0,
                3_600_000L,
                0.5,
                3_600_000L,
                ProgressAlerts.none());
    }
}
