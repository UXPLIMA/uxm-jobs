package com.uxplima.jobs.application.port;

import java.util.Optional;

import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.LedgerEntry;

public interface BlockLedger {

    Optional<LedgerEntry> at(BlockRef block);

    void write(LedgerEntry entry);

    int pruneBefore(long millis);
}
