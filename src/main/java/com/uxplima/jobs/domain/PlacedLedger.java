package com.uxplima.jobs.domain;

import java.util.Objects;
import java.util.Optional;

public record PlacedLedger(boolean enabled, long retentionMillis) {

    public enum Verdict {
        PAY,
        PLACED_BY_PLAYER,
        ALREADY_PAID_HERE;

        public boolean pays() {
            return this == PAY;
        }
    }

    public PlacedLedger {
        if (retentionMillis < 0) {
            throw new IllegalArgumentException("a retention window is zero or more, got: " + retentionMillis);
        }
    }

    public Verdict onWorldBlock(Optional<LedgerEntry> row, long nowMillis) {
        Objects.requireNonNull(row, "row");
        if (!enabled) {
            return Verdict.PAY;
        }
        return row.filter(entry -> entry.isLive(nowMillis, retentionMillis))
                .map(entry -> Verdict.PLACED_BY_PLAYER)
                .orElse(Verdict.PAY);
    }

    public Verdict onPlace(Optional<LedgerEntry> row, long nowMillis) {
        Objects.requireNonNull(row, "row");
        if (!enabled) {
            return Verdict.PAY;
        }
        return row.filter(entry -> entry.isLive(nowMillis, retentionMillis))
                .filter(LedgerEntry::paid)
                .map(entry -> Verdict.ALREADY_PAID_HERE)
                .orElse(Verdict.PAY);
    }

    public LedgerEntry marked(Optional<LedgerEntry> existing, BlockRef block, long nowMillis, boolean paidNow) {
        Objects.requireNonNull(existing, "existing");
        Objects.requireNonNull(block, "block");
        boolean everPaid = paidNow
                || existing.filter(entry -> entry.isLive(nowMillis, retentionMillis))
                        .map(LedgerEntry::paid)
                        .orElse(false);
        return new LedgerEntry(block, nowMillis, everPaid);
    }

    public boolean isStale(LedgerEntry entry, long nowMillis) {
        Objects.requireNonNull(entry, "entry");
        return retentionMillis > 0 && !entry.isLive(nowMillis, retentionMillis);
    }
}
