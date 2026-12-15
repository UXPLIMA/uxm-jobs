package com.uxplima.jobs.adapter.outbound.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.uxplima.jobs.application.port.PayoutLog;
import com.uxplima.jobs.domain.Payment;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlPayoutLog implements PayoutLog {

    private final String insertSql;
    private final String deleteOldSql;
    private final String sinceSql;

    private record Pending(UUID player, String job, String actionKey, String currency, double amount, long at) {}

    private final Database database;
    private final Logger logger;
    private final Queue<Pending> pending = new ConcurrentLinkedQueue<>();
    private final boolean enabled;

    public SqlPayoutLog(Database database, StorageSettings storage, Logger logger, boolean enabled) {
        Objects.requireNonNull(storage, "storage");
        this.insertSql = "INSERT INTO " + storage.table("payout")
                + " (player_id, job, action_key, currency, amount, paid_at) VALUES (?, ?, ?, ?, ?, ?)";
        this.deleteOldSql = "DELETE FROM " + storage.table("payout") + " WHERE paid_at < ?";
        this.sinceSql = "SELECT player_id, job, action_key, currency, SUM(amount) AS total, "
                + "COUNT(*) AS payments FROM " + storage.table("payout")
                + " WHERE paid_at >= ? GROUP BY player_id, job, action_key, currency";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.enabled = enabled;
    }

    @Override
    public void record(UUID player, Payment payment, long atMillis) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(payment, "payment");
        if (!enabled || !payment.isPaid()) {
            return;
        }
        pending.add(new Pending(
                player,
                payment.job().value(),
                payment.actionKey(),
                payment.currency().id(),
                payment.amount(),
                atMillis));
    }

    @Override
    public List<Row> since(long millis) {
        try {
            return database.transaction(sql -> sql.query(
                    sinceSql,
                    statement -> statement.setLong(1, millis),
                    row -> new Row(
                            UUID.fromString(row.getString("player_id")),
                            row.getString("job"),
                            row.getString("action_key"),
                            row.getString("currency"),
                            row.getDouble("total"),
                            row.getInt("payments"))));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the payout report", unreadable);
            return List.of();
        }
    }

    @Override
    public int pruneBefore(long millis) {
        try {
            return database.transaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, millis)));
        } catch (RuntimeException pruneFailed) {
            logger.warn("Cannot prune the payout log", pruneFailed);
            return 0;
        }
    }

    public void flush() {
        if (pending.isEmpty()) {
            return;
        }
        List<Pending> writing = new ArrayList<>();
        for (Pending row = pending.poll(); row != null; row = pending.poll()) {
            writing.add(row);
        }
        try {
            database.inTransaction(sql -> writing.forEach(row -> sql.update(insertSql, statement -> {
                statement.setString(1, row.player().toString());
                statement.setString(2, row.job());
                statement.setString(3, row.actionKey());
                statement.setString(4, row.currency());
                statement.setDouble(5, row.amount());
                statement.setLong(6, row.at());
            })));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store {} payout rows", writing.size(), writeFailed);
        }
    }

    public void flushEvery(Scheduler scheduler, java.time.Duration period) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(period, "period");
        scheduler.asyncTimer(period, period, handle -> flush());
    }
}
