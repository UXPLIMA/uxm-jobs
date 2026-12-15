package com.uxplima.jobs.domain;

import java.util.Objects;

public record LedgerEntry(BlockRef block, long markedAtMillis, boolean paid) {

    public LedgerEntry {
        Objects.requireNonNull(block, "block");
    }

    public boolean isLive(long nowMillis, long retentionMillis) {
        return retentionMillis <= 0 || nowMillis - markedAtMillis < retentionMillis;
    }
}
