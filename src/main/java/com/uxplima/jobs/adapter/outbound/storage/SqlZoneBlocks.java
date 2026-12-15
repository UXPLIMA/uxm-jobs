package com.uxplima.jobs.adapter.outbound.storage;

import java.util.List;
import java.util.Objects;

import com.uxplima.jobs.application.port.ZoneBlocks;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.ZoneBlock;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlZoneBlocks implements ZoneBlocks {

    private static final List<String> COLUMNS = List.of("zone", "world", "x", "y", "z", "material", "restore_at");
    private static final List<String> KEYS = List.of("world", "x", "y", "z");
    private final StorageSettings storage;

    private final String selectDueSql;
    private final String deleteOneSql;
    private final String deleteZoneSql;

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;

    public SqlZoneBlocks(Database database, StorageSettings storage, Scheduler scheduler, Logger logger) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectDueSql = "SELECT zone, world, x, y, z, material, restore_at FROM " + storage.table("zone_block")
                + " WHERE restore_at <= ? ORDER BY restore_at LIMIT ?";
        this.deleteOneSql =
                "DELETE FROM " + storage.table("zone_block") + " WHERE world = ? AND x = ? AND y = ? AND z = ?";
        this.deleteZoneSql = "DELETE FROM " + storage.table("zone_block") + " WHERE zone = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public void owe(ZoneBlock block) {
        Objects.requireNonNull(block, "block");
        scheduler.async(() -> store(block));
    }

    @Override
    public List<ZoneBlock> due(long nowMillis, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        try {
            return database.transaction(sql -> sql.query(
                    selectDueSql,
                    statement -> {
                        statement.setLong(1, nowMillis);
                        statement.setInt(2, limit);
                    },
                    row -> new ZoneBlock(
                            row.getString("zone"),
                            new BlockRef(row.getString("world"), row.getInt("x"), row.getInt("y"), row.getInt("z")),
                            row.getString("material"),
                            row.getLong("restore_at"))));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the blocks a zone owes back", unreadable);
            return List.of();
        }
    }

    @Override
    public void settled(BlockRef block) {
        Objects.requireNonNull(block, "block");
        try {
            database.inTransaction(sql -> sql.update(deleteOneSql, statement -> {
                statement.setString(1, block.world());
                statement.setInt(2, block.x());
                statement.setInt(3, block.y());
                statement.setInt(4, block.z());
            }));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot forget the zone block at {}", block, writeFailed);
        }
    }

    @Override
    public int forgetZone(String zone) {
        Objects.requireNonNull(zone, "zone");
        try {
            return database.transaction(sql -> sql.update(deleteZoneSql, statement -> statement.setString(1, zone)));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot forget the blocks of the zone {}", zone, writeFailed);
            return 0;
        }
    }

    private void store(ZoneBlock owed) {
        String upsert = database.dialect().upsert(storage.table("zone_block"), KEYS, COLUMNS);
        try {
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, owed.zone());
                statement.setString(2, owed.block().world());
                statement.setInt(3, owed.block().x());
                statement.setInt(4, owed.block().y());
                statement.setInt(5, owed.block().z());
                statement.setString(6, owed.material());
                statement.setLong(7, owed.restoreAtMillis());
            }));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot write the zone block at {}", owed.block(), writeFailed);
        }
    }
}
