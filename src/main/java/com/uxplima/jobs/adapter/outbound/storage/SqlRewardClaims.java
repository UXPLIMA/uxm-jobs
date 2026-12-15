package com.uxplima.jobs.adapter.outbound.storage;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.jobs.application.port.RewardClaims;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.jspecify.annotations.NullMarked;
import org.slf4j.Logger;

@NullMarked
public final class SqlRewardClaims implements RewardClaims, Listener {

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final String selectSql;
    private final String insertSql;
    private final Map<UUID, Set<String>> loaded = new ConcurrentHashMap<>();

    public SqlRewardClaims(Database database, StorageSettings storage, Scheduler scheduler, Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(storage, "storage");
        this.selectSql = "SELECT job, level FROM " + storage.table("reward_claim") + " WHERE player_id = ?";
        this.insertSql = "INSERT INTO " + storage.table("reward_claim")
                + " (player_id, job, level, claimed_at) VALUES (?, ?, ?, ?)";
    }

    @Override
    public boolean claimed(UUID player, JobId job, int level) {
        Set<String> held = loaded.get(Objects.requireNonNull(player, "player"));
        return held != null && held.contains(keyOf(job, level));
    }

    @Override
    public boolean claim(UUID player, JobId job, int level) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(job, "job");
        Set<String> held = loaded.computeIfAbsent(player, id -> ConcurrentHashMap.newKeySet());
        if (!held.add(keyOf(job, level))) {
            return false;
        }
        long now = System.currentTimeMillis();
        scheduler.async(() -> {
            try {
                database.inTransaction(sql -> sql.update(insertSql, statement -> {
                    statement.setString(1, player.toString());
                    statement.setString(2, job.value());
                    statement.setInt(3, level);
                    statement.setLong(4, now);
                }));
            } catch (RuntimeException writeFailed) {
                logger.warn(
                        "Cannot write the claim of the level {} reward of {} for {}", level, job, player, writeFailed);
            }
        });
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        Set<String> claims = ConcurrentHashMap.newKeySet();
        try {
            database.transaction(sql ->
                    sql.query(selectSql, statement -> statement.setString(1, player.toString()), row -> {
                        claims.add(keyOf(JobId.of(row.getString("job")), row.getInt("level")));
                        return Boolean.TRUE;
                    }));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the claimed rewards of {}", player, unreadable);
        }
        loaded.put(player, claims);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        loaded.remove(event.getPlayer().getUniqueId());
    }

    private static String keyOf(JobId job, int level) {
        return job.value() + "@" + level;
    }
}
