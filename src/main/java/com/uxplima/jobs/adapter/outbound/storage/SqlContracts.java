package com.uxplima.jobs.adapter.outbound.storage;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlContracts implements ContractRepository {

    private final StorageSettings storage;

    private final String selectSql;
    private final String deletePlayerSql;
    private final String countSql;
    private static final List<String> KEYS = List.of("player_id", "contract_id");
    private static final List<String> COLUMNS = List.of(
            "player_id",
            "contract_id",
            "job",
            "signed_at",
            "expires_at",
            "points",
            "promotion_goal",
            "promotion_due",
            "promotion_settled");

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final java.util.function.LongSupplier clock;
    private final Map<UUID, Map<String, SignedContract>> loaded = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmjobs:contract";

    public SqlContracts(
            Database database,
            StorageSettings storage,
            Scheduler scheduler,
            Logger logger,
            java.util.function.LongSupplier clock,
            DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectSql = "SELECT contract_id, job, signed_at, expires_at, points, promotion_goal, "
                + "promotion_due, promotion_settled FROM " + storage.table("contract") + " WHERE player_id = ?";
        this.deletePlayerSql = "DELETE FROM " + storage.table("contract") + " WHERE player_id = ?";
        this.countSql = "SELECT contract_id, COUNT(*) AS holders FROM " + storage.table("contract")
                + " WHERE expires_at > ? GROUP BY contract_id";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        sync.subscribe(CHANNEL, this::heard);
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Map<String, SignedContract> of(UUID player) {
        Objects.requireNonNull(player, "player");
        return loaded.getOrDefault(player, Map.of());
    }

    @Override
    public void save(UUID player, Map<String, SignedContract> contracts) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(contracts, "contracts");
        Map<String, SignedContract> copy = Map.copyOf(contracts);
        loaded.put(player, copy);
        scheduler.async(() -> write(player, copy));
    }

    @Override
    public Map<String, Integer> slotsTaken() {
        long now = clock.getAsLong();
        try {
            Map<String, Integer> counted = new HashMap<>();
            database.transaction(sql -> sql.query(countSql, statement -> statement.setLong(1, now), row -> {
                counted.put(row.getString("contract_id"), row.getInt("holders"));
                return Boolean.TRUE;
            }));
            return Map.copyOf(counted);
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot count the holders of each contract", unreadable);
            return Map.of();
        }
    }

    public void load(UUID player) {
        Objects.requireNonNull(player, "player");
        try {
            Map<String, SignedContract> found = new LinkedHashMap<>();
            database.transaction(sql ->
                    sql.query(selectSql, statement -> statement.setString(1, player.toString()), row -> {
                        found.put(
                                row.getString("contract_id"),
                                new SignedContract(
                                        row.getString("contract_id"),
                                        JobId.of(row.getString("job")),
                                        row.getLong("signed_at"),
                                        row.getLong("expires_at"),
                                        row.getDouble("points"),
                                        row.getDouble("promotion_goal"),
                                        row.getLong("promotion_due"),
                                        row.getInt("promotion_settled") != 0));
                        return Boolean.TRUE;
                    }));
            loaded.put(player, Map.copyOf(found));
        } catch (RuntimeException unreadable) {
            logger.error("Cannot read the contracts of {}", player, unreadable);
        }
    }

    public void forget(UUID player) {
        Map<String, SignedContract> held = loaded.remove(player);
        if (held != null) {
            scheduler.async(() -> write(player, held));
        }
    }

    public void flush() {
        loaded.forEach(this::write);
    }

    private void write(UUID player, Map<String, SignedContract> contracts) {
        String upsert = database.dialect().upsert(storage.table("contract"), KEYS, COLUMNS);
        try {
            database.inTransaction(sql -> {
                sql.update(deletePlayerSql, statement -> statement.setString(1, player.toString()));
                for (SignedContract signature : contracts.values()) {
                    sql.update(upsert, statement -> {
                        statement.setString(1, player.toString());
                        statement.setString(2, signature.contractId());
                        statement.setString(3, signature.job().value());
                        statement.setLong(4, signature.signedAtMillis());
                        statement.setLong(5, signature.expiresAtMillis());
                        statement.setDouble(6, signature.points());
                        statement.setDouble(7, signature.promotionGoal());
                        statement.setLong(8, signature.promotionDueMillis());
                        statement.setInt(9, signature.promotionSettled() ? 1 : 0);
                    });
                }
            });
            tell(player);
        } catch (RuntimeException writeFailed) {
            logger.error("Cannot store the contracts of {}", player, writeFailed);
        }
    }

    private void tell(UUID player) {
        try {
            sync.publish(CHANNEL, player.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the contracts of a player changed: {}", player, notTold);
        }
    }

    private void heard(String message) {
        UUID player = UUID.fromString(message);
        if (loaded.containsKey(player)) {
            load(player);
        }
    }
}
