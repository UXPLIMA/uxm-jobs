package com.uxplima.jobs.adapter.outbound.storage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.SignRepository;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.JobSign;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import org.slf4j.Logger;

public final class SqlSigns implements SignRepository {

    private static final List<String> COLUMNS = List.of("world", "x", "y", "z", "kind", "job", "place");
    private static final List<String> KEYS = List.of("world", "x", "y", "z");
    private final StorageSettings storage;

    private final String selectAllSql;
    private final String deleteOneSql;

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final Map<BlockRef, JobSign> hanging = new ConcurrentHashMap<>();

    public SqlSigns(Database database, StorageSettings storage, Scheduler scheduler, Logger logger) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectAllSql = "SELECT world, x, y, z, kind, job, place FROM " + storage.table("sign");
        this.deleteOneSql = "DELETE FROM " + storage.table("sign") + " WHERE world = ? AND x = ? AND y = ? AND z = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void load() {
        try {
            List<JobSign> rows = database.transaction(sql -> sql.query(selectAllSql, statement -> {}, row -> {
                BlockRef block =
                        new BlockRef(row.getString("world"), row.getInt("x"), row.getInt("y"), row.getInt("z"));
                JobSign.Kind kind = JobSign.Kind.byId(row.getString("kind")).orElse(JobSign.Kind.JOIN);
                return new JobSign(block, kind, JobId.of(row.getString("job")), Math.max(1, row.getInt("place")));
            }));
            hanging.clear();
            rows.forEach(sign -> hanging.put(sign.block(), sign));
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot read the job signs", unreadable);
        }
    }

    @Override
    public List<JobSign> all() {
        return List.copyOf(hanging.values());
    }

    @Override
    public Optional<JobSign> at(BlockRef block) {
        Objects.requireNonNull(block, "block");
        return Optional.ofNullable(hanging.get(block));
    }

    @Override
    public void save(JobSign sign) {
        Objects.requireNonNull(sign, "sign");
        hanging.put(sign.block(), sign);
        scheduler.async(() -> store(sign));
    }

    @Override
    public boolean remove(BlockRef block) {
        Objects.requireNonNull(block, "block");
        if (hanging.remove(block) == null) {
            return false;
        }
        scheduler.async(() -> {
            try {
                database.inTransaction(sql -> sql.update(deleteOneSql, statement -> {
                    statement.setString(1, block.world());
                    statement.setInt(2, block.x());
                    statement.setInt(3, block.y());
                    statement.setInt(4, block.z());
                }));
            } catch (RuntimeException writeFailed) {
                logger.warn("Cannot take down the sign at {}", block, writeFailed);
            }
        });
        return true;
    }

    private void store(JobSign sign) {
        String upsert = database.dialect().upsert(storage.table("sign"), KEYS, COLUMNS);
        try {
            database.inTransaction(sql -> sql.update(upsert, statement -> {
                statement.setString(1, sign.block().world());
                statement.setInt(2, sign.block().x());
                statement.setInt(3, sign.block().y());
                statement.setInt(4, sign.block().z());
                statement.setString(5, sign.kind().id());
                statement.setString(6, sign.job().value());
                statement.setInt(7, sign.rank());
            }));
        } catch (RuntimeException writeFailed) {
            logger.warn("Cannot write the sign at {}", sign.block(), writeFailed);
        }
    }
}
