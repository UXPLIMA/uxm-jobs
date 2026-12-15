package com.uxplima.jobs.adapter.outbound.storage;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.jobs.application.port.ExploredChunks;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;
import org.slf4j.Logger;

public final class SqlExploredChunks implements ExploredChunks {

    private final String mineSql;
    private final String visitorsSql;
    private final String insertSql;
    private final String deleteOldSql;
    private final String overCapSql;
    private final String trimSql;

    private final Database database;
    private final Logger logger;

    public SqlExploredChunks(Database database, StorageSettings storage, Logger logger) {
        Objects.requireNonNull(storage, "storage");
        this.mineSql = "SELECT visited_at FROM " + storage.table("explored")
                + " WHERE player_id = ? AND world = ? AND chunk_x = ? AND chunk_z = ?";
        this.visitorsSql = "SELECT COUNT(*) AS visitors FROM " + storage.table("explored")
                + " WHERE world = ? AND chunk_x = ? AND chunk_z = ?";
        this.insertSql = "INSERT INTO " + storage.table("explored")
                + " (player_id, world, chunk_x, chunk_z, visited_at) VALUES (?, ?, ?, ?, ?)";
        this.deleteOldSql = "DELETE FROM " + storage.table("explored") + " WHERE visited_at < ?";
        this.overCapSql = "SELECT player_id, COUNT(*) AS held FROM " + storage.table("explored")
                + " GROUP BY player_id HAVING COUNT(*) > ?";
        this.trimSql = "DELETE FROM " + storage.table("explored") + " WHERE player_id = ? AND visited_at < "
                + "(SELECT MIN(kept.visited_at) FROM (SELECT visited_at FROM " + storage.table("explored")
                + " WHERE player_id = ? ORDER BY visited_at DESC LIMIT ?) kept)";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public OptionalInt visit(UUID player, String world, int chunkX, int chunkZ, long nowMillis) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");
        try {
            return database.transaction(sql -> {
                if (beenHereBefore(sql, player, world, chunkX, chunkZ)) {
                    return OptionalInt.empty();
                }
                int before = visitorsOf(sql, world, chunkX, chunkZ);
                writeTheVisit(sql, player, world, chunkX, chunkZ, nowMillis);
                return OptionalInt.of(before + 1);
            });
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the explored chunks of {}", player, unreadable);
            return OptionalInt.empty();
        }
    }

    private boolean beenHereBefore(TxSql sql, UUID player, String world, int chunkX, int chunkZ) {
        return sql.queryFirst(
                        mineSql,
                        statement -> {
                            statement.setString(1, player.toString());
                            statement.setString(2, world);
                            statement.setInt(3, chunkX);
                            statement.setInt(4, chunkZ);
                        },
                        row -> row.getLong("visited_at"))
                .isPresent();
    }

    private int visitorsOf(TxSql sql, String world, int chunkX, int chunkZ) {
        return sql.queryFirst(
                        visitorsSql,
                        statement -> {
                            statement.setString(1, world);
                            statement.setInt(2, chunkX);
                            statement.setInt(3, chunkZ);
                        },
                        row -> row.getInt("visitors"))
                .orElse(0);
    }

    private void writeTheVisit(TxSql sql, UUID player, String world, int chunkX, int chunkZ, long nowMillis) {
        sql.update(insertSql, statement -> {
            statement.setString(1, player.toString());
            statement.setString(2, world);
            statement.setInt(3, chunkX);
            statement.setInt(4, chunkZ);
            statement.setLong(5, nowMillis);
        });
    }

    @Override
    public int pruneBefore(long millis) {
        try {
            return database.transaction(sql -> sql.update(deleteOldSql, statement -> statement.setLong(1, millis)));
        } catch (RuntimeException pruneFailed) {
            logger.warn("Cannot prune the explored chunks", pruneFailed);
            return 0;
        }
    }

    @Override
    public int trimTo(int rows) {
        if (rows <= 0) {
            return 0;
        }
        try {
            List<String> over = database.transaction(sql ->
                    sql.query(overCapSql, statement -> statement.setInt(1, rows), row -> row.getString("player_id")));
            int dropped = 0;
            for (String player : over) {
                dropped += database.transaction(sql -> sql.update(trimSql, statement -> {
                    statement.setString(1, player);
                    statement.setString(2, player);
                    statement.setInt(3, rows);
                }));
            }
            return dropped;
        } catch (RuntimeException trimFailed) {
            logger.warn("Cannot trim the explored chunks to {} rows a player", rows, trimFailed);
            return 0;
        }
    }
}
