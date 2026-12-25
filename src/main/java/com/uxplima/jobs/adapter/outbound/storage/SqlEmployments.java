package com.uxplima.jobs.adapter.outbound.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import net.kyori.adventure.text.Component;

import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.domain.Archive;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sql.TxSql;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlEmployments implements EmploymentRepository, Listener {

    private final StorageSettings storage;

    private final String selectEmploymentSql;
    private final String selectArchiveSql;
    private final String selectPointsSql;
    private final String deleteEmploymentSql;
    private final String deleteArchiveSql;
    private final String deletePointsSql;
    private final String countSeatsSql;
    private final String topInJobSql;
    private final String topOverallSql;

    private static final List<String> EMPLOYMENT_COLUMNS = List.of("player_id", "job", "experience", "joined_at");
    private static final List<String> ARCHIVE_COLUMNS =
            List.of("player_id", "job", "experience", "left_at", "departures");
    private static final List<String> POINTS_COLUMNS = List.of("player_id", "balance");

    private final Database database;
    private final Scheduler scheduler;
    private final Logger logger;
    private final PlayerNameSource names;
    private final Map<UUID, PlayerJobs> loaded = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;
    private final Supplier<Component> refusal;

    static final String CHANNEL = "uxmjobs:record";

    public SqlEmployments(
            Database database,
            StorageSettings storage,
            Scheduler scheduler,
            Logger logger,
            PlayerNameSource names,
            DataSynchronizer sync,
            Supplier<Component> refusal) {
        this.refusal = Objects.requireNonNull(refusal, "refusal");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.selectEmploymentSql =
                "SELECT job, experience, joined_at FROM " + storage.table("employment") + " WHERE player_id = ?";
        this.selectArchiveSql =
                "SELECT job, experience, left_at, departures FROM " + storage.table("archive") + " WHERE player_id = ?";
        this.selectPointsSql = "SELECT balance FROM " + storage.table("points") + " WHERE player_id = ?";
        this.deleteEmploymentSql = "DELETE FROM " + storage.table("employment") + " WHERE player_id = ?";
        this.deleteArchiveSql = "DELETE FROM " + storage.table("archive") + " WHERE player_id = ?";
        this.deletePointsSql = "DELETE FROM " + storage.table("points") + " WHERE player_id = ?";
        this.countSeatsSql = "SELECT job, COUNT(*) AS holders FROM " + storage.table("employment") + " GROUP BY job";
        this.topInJobSql = "SELECT player_id, experience FROM " + storage.table("employment")
                + " WHERE job = ? ORDER BY experience DESC LIMIT ?";
        this.topOverallSql = "SELECT e.player_id, e.job, e.experience FROM " + storage.table("employment")
                + " e JOIN (SELECT player_id FROM " + storage.table("employment")
                + " GROUP BY player_id ORDER BY SUM(experience) DESC LIMIT ?) t ON t.player_id = e.player_id";
        this.database = Objects.requireNonNull(database, "database");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        sync.subscribe(CHANNEL, this::heard);
        this.names = Objects.requireNonNull(names, "names");
    }

    @FunctionalInterface
    public interface PlayerNameSource {
        String nameOf(UUID player);
    }

    @Override
    public PlayerJobs of(UUID player) {
        Objects.requireNonNull(player, "player");
        PlayerJobs held = loaded.get(player);
        return held == null ? PlayerJobs.NONE : held;
    }

    @Override
    public void save(UUID player, PlayerJobs jobs) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(jobs, "jobs");
        loaded.put(player, jobs);
        scheduler.async(() -> write(player, jobs));
    }

    @Override
    public void erase(UUID player) {
        Objects.requireNonNull(player, "player");
        database.inTransaction(sql -> {
            for (String delete : List.of(deleteEmploymentSql, deleteArchiveSql, deletePointsSql)) {
                sql.update(delete, statement -> statement.setString(1, player.toString()));
            }
        });
        loaded.computeIfPresent(player, (id, held) -> PlayerJobs.NONE);
        tell(player);
    }

    public PlayerJobs readNow(UUID player) {
        Objects.requireNonNull(player, "player");
        PlayerJobs held = loaded.get(player);
        return held == null ? read(player) : held;
    }

    public void flush() {
        loaded.forEach(this::write);
    }

    @Override
    public Map<JobId, Integer> seatsTaken() {
        try {
            Map<JobId, Integer> counted = new HashMap<>();
            database.transaction(sql -> sql.query(countSeatsSql, statement -> {}, row -> {
                counted.put(JobId.of(row.getString("job")), row.getInt("holders"));
                return Boolean.TRUE;
            }));
            return Map.copyOf(counted);
        } catch (RuntimeException unreadable) {
            logger.warn("Cannot count the holders of each job", unreadable);
            return Map.of();
        }
    }

    @Override
    public List<LeaderboardRow> top(JobId job, int limit) {
        Objects.requireNonNull(job, "job");
        return database.transaction(sql -> sql.query(
                topInJobSql,
                statement -> {
                    statement.setString(1, job.value());
                    statement.setInt(2, Math.max(1, limit));
                },
                this::toRow));
    }

    @Override
    public List<JobExperience> topOverallRows(int limit) {
        return database.transaction(sql ->
                sql.query(topOverallSql, statement -> statement.setInt(1, Math.max(1, limit)), this::toJobRow));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            loaded.put(player, read(player));
        } catch (RuntimeException unreadable) {
            logger.error("Cannot read the jobs of {}", player, unreadable);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, refusal.get());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        PlayerJobs held = loaded.remove(player);
        if (held != null) {
            scheduler.async(() -> write(player, held));
        }
    }

    private PlayerJobs read(UUID player) {
        return database.transaction(sql -> {
            Map<JobId, Employment> employments = new TreeMap<>();
            sql.query(selectEmploymentSql, statement -> statement.setString(1, player.toString()), row -> {
                JobId job = JobId.of(row.getString("job"));
                employments.put(job, new Employment(job, row.getDouble("experience"), row.getLong("joined_at")));
                return Boolean.TRUE;
            });
            Map<JobId, Archive> archives = new TreeMap<>();
            sql.query(selectArchiveSql, statement -> statement.setString(1, player.toString()), row -> {
                JobId job = JobId.of(row.getString("job"));
                archives.put(
                        job,
                        new Archive(
                                job,
                                row.getDouble("experience"),
                                row.getLong("left_at"),
                                Math.max(1, row.getInt("departures"))));
                return Boolean.TRUE;
            });
            double points = sql.queryFirst(
                            selectPointsSql,
                            statement -> statement.setString(1, player.toString()),
                            row -> row.getDouble("balance"))
                    .orElse(0.0);
            return new PlayerJobs(employments, archives, points);
        });
    }

    private void write(UUID player, PlayerJobs jobs) {
        String employmentUpsert =
                database.dialect().upsert(storage.table("employment"), List.of("player_id", "job"), EMPLOYMENT_COLUMNS);
        String archiveUpsert =
                database.dialect().upsert(storage.table("archive"), List.of("player_id", "job"), ARCHIVE_COLUMNS);
        String pointsUpsert = database.dialect().upsert(storage.table("points"), "player_id", POINTS_COLUMNS);
        try {
            database.inTransaction(sql -> {
                sql.update(deleteEmploymentSql, statement -> statement.setString(1, player.toString()));
                writeEmployments(sql, employmentUpsert, player, jobs);
                writeArchives(sql, archiveUpsert, player, jobs);
                sql.update(pointsUpsert, statement -> {
                    statement.setString(1, player.toString());
                    statement.setDouble(2, jobs.points());
                });
            });
            tell(player);
        } catch (RuntimeException writeFailed) {
            logger.error("Cannot store the jobs of {}", player, writeFailed);
        }
    }

    private void tell(UUID player) {
        try {
            sync.publish(CHANNEL, player.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the job record of a player changed: {}", player, notTold);
        }
    }

    private void heard(String message) {
        UUID player = UUID.fromString(message);
        if (!loaded.containsKey(player)) {
            return;
        }
        PlayerJobs fresh = read(player);
        loaded.computeIfPresent(player, (ignored, held) -> fresh);
    }

    private static void writeEmployments(TxSql sql, String upsert, UUID player, PlayerJobs jobs) {
        for (Employment employment : jobs.employments().values()) {
            sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, employment.job().value());
                statement.setDouble(3, employment.experience());
                statement.setLong(4, employment.joinedAtMillis());
            });
        }
    }

    private static void writeArchives(TxSql sql, String upsert, UUID player, PlayerJobs jobs) {
        for (Archive archive : jobs.archives().values()) {
            sql.update(upsert, statement -> {
                statement.setString(1, player.toString());
                statement.setString(2, archive.job().value());
                statement.setDouble(3, archive.experience());
                statement.setLong(4, archive.leftAtMillis());
                statement.setInt(5, archive.departures());
            });
        }
    }

    private JobExperience toJobRow(ResultSet row) throws SQLException {
        UUID player = UUID.fromString(row.getString("player_id"));
        return new JobExperience(
                player, names.nameOf(player), JobId.of(row.getString("job")), row.getDouble("experience"));
    }

    private LeaderboardRow toRow(ResultSet row) throws SQLException {
        UUID player = UUID.fromString(row.getString("player_id"));
        double experience = row.getDouble("experience");
        return new LeaderboardRow(player, names.nameOf(player), 0, experience);
    }

    public List<UUID> everyKnownPlayer() {
        List<UUID> found = new ArrayList<>();
        database.transaction(sql ->
                sql.query("SELECT DISTINCT player_id FROM " + storage.table("employment"), statement -> {}, row -> {
                    found.add(UUID.fromString(row.getString("player_id")));
                    return Boolean.TRUE;
                }));
        return List.copyOf(found);
    }
}
