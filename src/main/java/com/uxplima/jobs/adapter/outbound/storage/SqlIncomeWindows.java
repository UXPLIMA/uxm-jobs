package com.uxplima.jobs.adapter.outbound.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.IncomeWindows;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlIncomeWindows implements IncomeWindows {

    private final StorageSettings storage;

    private final String selectSql;
    private final String deletePlayerSql;
    private static final int SWEEP_ABOVE = 64;
    private static final List<String> KEYS = List.of("player_id", "currency");
    private static final List<String> COLUMNS = List.of("player_id", "currency", "gross", "window_start");

    private record Key(UUID player, Currency currency) {}

    private final Database database;
    private final Logger logger;
    private final java.util.function.LongSupplier clock;
    private final long windowMillis;
    private final Map<Key, Double> gross = new ConcurrentHashMap<>();
    private final Map<UUID, Long> windowStart = new ConcurrentHashMap<>();

    public SqlIncomeWindows(
            Database database,
            StorageSettings storage,
            Logger logger,
            java.util.function.LongSupplier clock,
            long windowMillis) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectSql =
                "SELECT currency, gross, window_start FROM " + storage.table("income") + " WHERE player_id = ?";
        this.deletePlayerSql = "DELETE FROM " + storage.table("income") + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (windowMillis <= 0) {
            throw new IllegalArgumentException("an income window is longer than nothing, got: " + windowMillis);
        }
        this.windowMillis = windowMillis;
    }

    @Override
    public double earned(UUID player, Currency currency) {
        rollIfDue(player, clock.getAsLong());
        return gross.getOrDefault(new Key(player, currency), 0.0);
    }

    @Override
    public void add(UUID player, Currency currency, double amount) {
        long now = clock.getAsLong();
        rollIfDue(player, now);
        windowStart.putIfAbsent(player, now);
        gross.merge(new Key(player, currency), amount, Double::sum);
        if (windowStart.size() > SWEEP_ABOVE) {
            rollWindows(now);
        }
    }

    @Override
    public long resetsAt(UUID player) {
        return windowStart.getOrDefault(player, clock.getAsLong()) + windowMillis;
    }

    @Override
    public void rollWindows(long nowMillis) {
        for (UUID player : List.copyOf(windowStart.keySet())) {
            rollIfDue(player, nowMillis);
        }
    }

    private void rollIfDue(UUID player, long nowMillis) {
        Long started = windowStart.get(player);
        if (started == null || nowMillis - started < windowMillis || !windowStart.remove(player, started)) {
            return;
        }
        for (Currency currency : Currency.values()) {
            gross.remove(new Key(player, currency));
        }
        clear(player);
    }

    int remembered() {
        return windowStart.size();
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        long now = clock.getAsLong();
        try {
            database.transaction(sql ->
                    sql.query(selectSql, statement -> statement.setString(1, player.toString()), row -> {
                        long started = row.getLong("window_start");
                        if (now - started >= windowMillis) {
                            return Boolean.TRUE;
                        }
                        java.util.Optional<Currency> currency = Currency.byId(row.getString("currency"));
                        if (currency.isPresent()) {
                            gross.put(new Key(player, currency.get()), row.getDouble("gross"));
                            windowStart.put(player, started);
                        }
                        return Boolean.TRUE;
                    }));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the income window of {}", player, unreadable);
        }
    }

    public void flush() {
        String upsert = database.dialect().upsert(storage.table("income"), KEYS, COLUMNS);
        Map<Key, Double> writing = Map.copyOf(gross);
        try {
            database.inTransaction(sql -> writing.forEach((key, amount) -> sql.update(upsert, statement -> {
                statement.setString(1, key.player().toString());
                statement.setString(2, key.currency().id());
                statement.setDouble(3, amount);
                statement.setLong(4, windowStart.getOrDefault(key.player(), clock.getAsLong()));
            })));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store {} income windows", writing.size(), writeFailed);
        }
    }

    private void clear(UUID player) {
        try {
            database.inTransaction(
                    sql -> sql.update(deletePlayerSql, statement -> statement.setString(1, player.toString())));
        } catch (RuntimeException deleteFailed) {
            logger.warn("Cannot clear the income window of {}", player, deleteFailed);
        }
    }
}
