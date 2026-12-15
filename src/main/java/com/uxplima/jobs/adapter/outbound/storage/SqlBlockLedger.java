package com.uxplima.jobs.adapter.outbound.storage;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.BlockLedger;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.LedgerEntry;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlBlockLedger implements BlockLedger {

    private final StorageSettings storage;

    private final String selectSql;
    private final String deleteOldSql;
    private static final java.util.List<String> COLUMNS =
            java.util.List.of("world", "x", "y", "z", "marked_at", "paid");
    private static final java.util.List<String> KEYS = java.util.List.of("world", "x", "y", "z");

    private static final int CACHE_LIMIT = 50_000;

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final Map<BlockRef, Optional<LedgerEntry>> cache = new ConcurrentHashMap<>();

    public SqlBlockLedger(Database database, StorageSettings storage, Scheduler scheduler, Logger logger) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectSql = "SELECT marked_at, paid FROM " + storage.table("ledger")
                + " WHERE world = ? AND x = ? AND y = ? AND z = ?";
        this.deleteOldSql = "DELETE FROM " + storage.table("ledger") + " WHERE marked_at < ?";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public Optional<LedgerEntry> at(BlockRef block) {
        Objects.requireNonNull(block, "block");
        Optional<LedgerEntry> known = cache.get(block);
        if (known != null) {
            return known;
        }
        Optional<LedgerEntry> read = read(block);
        remember(block, read);
        return read;
    }

    @Override
    public void write(LedgerEntry entry) {
        Objects.requireNonNull(entry, "entry");
        remember(entry.block(), Optional.of(entry));
        scheduler.async(() -> store(entry));
    }

    @Override
    public int pruneBefore(long millis) {
        cache.values()
                .removeIf(
                        row -> row.map(entry -> entry.markedAtMillis() < millis).orElse(true));
        try {
            return database.transaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, millis)));
        } catch (RuntimeException pruneFailed) {
            logger.warn("Cannot prune the placed block ledger", pruneFailed);
            return 0;
        }
    }

    private void remember(BlockRef block, Optional<LedgerEntry> row) {
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(block, row);
    }

    private Optional<LedgerEntry> read(BlockRef block) {
        try {
            return database.transaction(sql -> sql.queryFirst(
                    selectSql,
                    statement -> {
                        statement.setString(1, block.world());
                        statement.setInt(2, block.x());
                        statement.setInt(3, block.y());
                        statement.setInt(4, block.z());
                    },
                    row -> new LedgerEntry(block, row.getLong("marked_at"), row.getInt("paid") != 0)));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the ledger row at {}", block, unreadable);
            return Optional.of(new LedgerEntry(block, System.currentTimeMillis(), true));
        }
    }

    private void store(LedgerEntry entry) {
        String upsert = database.dialect().upsert(storage.table("ledger"), KEYS, COLUMNS);
        try {
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, entry.block().world());
                statement.setInt(2, entry.block().x());
                statement.setInt(3, entry.block().y());
                statement.setInt(4, entry.block().z());
                statement.setLong(5, entry.markedAtMillis());
                statement.setInt(6, entry.paid() ? 1 : 0);
            }));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store the ledger row at {}", entry.block(), writeFailed);
        }
    }
}
