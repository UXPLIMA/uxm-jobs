package com.uxplima.jobs.adapter.outbound.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.DecayCounters;
import com.uxplima.jobs.domain.DecayCounter;
import com.uxplima.jobs.domain.RegionKey;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlDecayCounters implements DecayCounters {

    private final StorageSettings storage;

    private final String selectForPlayerSql;
    private final String deleteOldSql;
    private static final List<String> KEYS = List.of("player_id", "target", "world", "region_x", "region_z");
    private static final List<String> COLUMNS =
            List.of("player_id", "target", "world", "region_x", "region_z", "count", "updated_at");

    private record Key(UUID player, String target, RegionKey region) {}

    private final Database database;
    private final Logger logger;
    private final Map<Key, DecayCounter> counters = new ConcurrentHashMap<>();
    private final Map<Key, DecayCounter> dirty = new ConcurrentHashMap<>();

    public SqlDecayCounters(Database database, StorageSettings storage, Logger logger) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectForPlayerSql = "SELECT target, world, region_x, region_z, count, updated_at FROM "
                + storage.table("decay") + " WHERE player_id = ?";
        this.deleteOldSql = "DELETE FROM " + storage.table("decay") + " WHERE updated_at < ?";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public DecayCounter of(UUID player, String target, RegionKey region) {
        DecayCounter known = counters.get(new Key(player, target, region));
        return known == null ? DecayCounter.fresh(0) : known;
    }

    @Override
    public void save(UUID player, String target, RegionKey region, DecayCounter counter) {
        Key key = new Key(player, target, region);
        counters.put(key, counter);
        dirty.put(key, counter);
    }

    @Override
    public int pruneBefore(long millis) {
        counters.values().removeIf(counter -> counter.updatedAtMillis() < millis);
        try {
            return database.transaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, millis)));
        } catch (RuntimeException pruneFailed) {
            logger.warn("Cannot prune the decay counters", pruneFailed);
            return 0;
        }
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            database.transaction(sql ->
                    sql.query(selectForPlayerSql, statement -> statement.setString(1, player.toString()), row -> {
                        RegionKey region =
                                new RegionKey(row.getString("world"), row.getInt("region_x"), row.getInt("region_z"));
                        counters.put(
                                new Key(player, row.getString("target"), region),
                                new DecayCounter(row.getInt("count"), row.getLong("updated_at")));
                        return Boolean.TRUE;
                    }));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the decay counters of {}", player, unreadable);
        }
    }

    public void flush() {
        if (dirty.isEmpty()) {
            return;
        }
        Map<Key, DecayCounter> writing = Map.copyOf(dirty);
        dirty.keySet().removeAll(writing.keySet());
        String upsert = database.dialect().upsert(storage.table("decay"), KEYS, COLUMNS);
        try {
            database.inTransaction(sql -> writing.forEach((key, counter) -> sql.update(upsert, statement -> {
                statement.setString(1, key.player().toString());
                statement.setString(2, key.target());
                statement.setString(3, key.region().world());
                statement.setInt(4, key.region().x());
                statement.setInt(5, key.region().z());
                statement.setInt(6, counter.count());
                statement.setLong(7, counter.updatedAtMillis());
            })));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store {} decay counters", writing.size(), writeFailed);
        }
    }

    public void flushEvery(Scheduler scheduler, java.time.Duration period) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(period, "period");
        scheduler.asyncTimer(period, period, handle -> flush());
    }
}
