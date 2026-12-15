package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.BoosterSource;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.PlayerNodes;
import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Formula;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class LiveBoosters implements BoosterSource {

    private final StorageSettings storage;

    private final String selectLiveSql;
    private final String deleteOneSql;
    private final String deleteOldSql;
    private static final List<String> COLUMNS =
            List.of("id", "player_id", "multiplier", "jobs", "currencies", "expires_at");

    private final Database database;
    private final PlayerNodes nodes;
    private final Clock clock;
    private final Logger logger;
    private final Map<String, Booster.Timed> timed = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmjobs:booster";

    private volatile List<Booster.ByPermission> byPermission = List.of();
    private volatile List<Booster.Scheduled> scheduled = List.of();

    public LiveBoosters(
            Database database,
            StorageSettings storage,
            PlayerNodes nodes,
            Clock clock,
            Logger logger,
            DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectLiveSql = "SELECT id, player_id, multiplier, jobs, currencies, expires_at FROM "
                + storage.table("booster") + " WHERE expires_at > ?";
        this.deleteOneSql = "DELETE FROM " + storage.table("booster") + " WHERE id = ?";
        this.deleteOldSql = "DELETE FROM " + storage.table("booster") + " WHERE expires_at <= ?";
        this.database = Objects.requireNonNull(database, "database");
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.logger = Objects.requireNonNull(logger, "logger");
        sync.subscribe(CHANNEL, this::heard);
    }

    public void useFiles(List<Booster.ByPermission> permission, List<Booster.Scheduled> calendar) {
        this.byPermission = List.copyOf(Objects.requireNonNull(permission, "permission"));
        this.scheduled = List.copyOf(Objects.requireNonNull(calendar, "calendar"));
    }

    @Override
    public List<Booster> liveFor(UUID player, JobId job, Currency currency, long nowMillis) {
        Objects.requireNonNull(player, "player");
        List<Booster> found = new ArrayList<>();
        for (Booster.ByPermission booster : byPermission) {
            if (booster.covers(job, currency) && nodes.has(player, booster.node())) {
                found.add(booster);
            }
        }
        for (Booster.Scheduled booster : scheduled) {
            if (booster.covers(job, currency) && booster.isLive(clock.now())) {
                found.add(booster);
            }
        }
        for (Booster.Timed booster : timed.values()) {
            if (booster.covers(job, currency) && booster.isLive(nowMillis) && booster.appliesTo(player)) {
                found.add(booster);
            }
        }
        return List.copyOf(found);
    }

    public List<Booster> everyLiveBooster(UUID player, long nowMillis) {
        List<Booster> found = new ArrayList<>();
        for (Booster.ByPermission booster : byPermission) {
            if (nodes.has(player, booster.node())) {
                found.add(booster);
            }
        }
        scheduled.stream().filter(booster -> booster.isLive(clock.now())).forEach(found::add);
        timed.values().stream()
                .filter(booster -> booster.isLive(nowMillis) && booster.appliesTo(player))
                .forEach(found::add);
        return List.copyOf(found);
    }

    public Booster.Timed start(
            String id,
            @Nullable UUID player,
            Formula multiplier,
            Set<JobId> jobs,
            Set<Currency> currencies,
            Duration duration) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(multiplier, "multiplier");
        Objects.requireNonNull(duration, "duration");
        Booster.Timed booster =
                new Booster.Timed(id, player, multiplier, jobs, currencies, clock.millis() + duration.toMillis());
        timed.put(id, booster);
        write(booster);
        tell(id);
        return booster;
    }

    public boolean stop(String id) {
        Objects.requireNonNull(id, "id");
        boolean removed = timed.remove(id) != null;
        try {
            database.inTransaction(sql -> sql.update(deleteOneSql, statement -> statement.setString(1, id)));
            tell(id);
        } catch (RuntimeException deleteFailed) {
            logger.warn("Cannot delete the timed booster {}", id, deleteFailed);
        }
        return removed;
    }

    private void tell(String id) {
        try {
            sync.publish(CHANNEL, id);
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the booster {} changed", id, notTold);
        }
    }

    private void heard(String id) {
        long now = clock.millis();
        Map<String, Booster.Timed> live = new java.util.HashMap<>();
        database.transaction(sql -> sql.query(selectLiveSql, statement -> statement.setLong(1, now), row -> {
            Booster.Timed booster = rowOf(row);
            live.put(booster.id(), booster);
            return Boolean.TRUE;
        }));
        timed.keySet().retainAll(live.keySet());
        timed.putAll(live);
    }

    public void load() {
        long now = clock.millis();
        try {
            database.transaction(sql -> sql.query(selectLiveSql, statement -> statement.setLong(1, now), row -> {
                Booster.Timed booster = rowOf(row);
                timed.put(booster.id(), booster);
                return Boolean.TRUE;
            }));
            database.inTransaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, now)));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the timed boosters", unreadable);
        }
    }

    private static Booster.Timed rowOf(java.sql.ResultSet row) throws java.sql.SQLException {
        String stored = row.getString("player_id");
        return new Booster.Timed(
                row.getString("id"),
                stored == null ? null : UUID.fromString(stored),
                Formula.of(row.getString("multiplier")),
                jobsOf(row.getString("jobs")),
                currenciesOf(row.getString("currencies")),
                row.getLong("expires_at"));
    }

    public void expire() {
        long now = clock.millis();
        timed.values().removeIf(booster -> !booster.isLive(now));
    }

    private void write(Booster.Timed booster) {
        String upsert = database.dialect().upsert(storage.table("booster"), "id", COLUMNS);
        try {
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, booster.id());
                statement.setString(
                        2, booster.player() == null ? null : booster.player().toString());
                statement.setString(3, booster.multiplier().source());
                statement.setString(
                        4,
                        String.join(
                                ",", booster.jobs().stream().map(JobId::value).toList()));
                statement.setString(
                        5,
                        String.join(
                                ",",
                                booster.currencies().stream().map(Currency::id).toList()));
                statement.setLong(6, booster.expiresAtMillis());
            }));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot store the timed booster {}", booster.id(), writeFailed);
        }
    }

    private static final java.util.regex.Pattern COMMA = java.util.regex.Pattern.compile(",");

    private static Set<JobId> jobsOf(String stored) {
        Set<JobId> found = new TreeSet<>();
        for (String word : COMMA.split(stored, -1)) {
            if (!word.isBlank()) {
                found.add(JobId.of(word));
            }
        }
        return found;
    }

    private static Set<Currency> currenciesOf(String stored) {
        Set<Currency> found = EnumSet.noneOf(Currency.class);
        for (String word : COMMA.split(stored, -1)) {
            Currency.byId(word).ifPresent(found::add);
        }
        return found;
    }
}
