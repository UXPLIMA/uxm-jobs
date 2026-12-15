package com.uxplima.jobs.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.jspecify.annotations.Nullable;

public final class Leaderboards {

    public record Row(UUID player, String name, int level, double experience) {}

    private final EmploymentRepository repository;
    private final JobCatalogue catalogue;
    private final int size;

    private final Map<JobId, List<Row>> perJob = new ConcurrentHashMap<>();
    private volatile List<Row> overall = List.of();

    private volatile boolean refreshed;

    public Leaderboards(EmploymentRepository repository, JobCatalogue catalogue, int size) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.size = Math.max(1, size);
    }

    public List<Row> of(@Nullable JobId job) {
        if (job == null) {
            return List.of();
        }
        return perJob.getOrDefault(job, List.of());
    }

    public List<Row> overall() {
        return overall;
    }

    public boolean ready() {
        return refreshed;
    }

    public void refresh() {
        for (Job job : catalogue.all()) {
            perJob.put(job.id(), rowsFor(job));
        }
        overall = overallFrom(repository.topOverallRows(size));
        refreshed = true;
    }

    private List<Row> overallFrom(List<EmploymentRepository.JobExperience> rows) {
        Map<UUID, Row> totals = new java.util.LinkedHashMap<>();
        for (EmploymentRepository.JobExperience row : rows) {
            int level = catalogue
                    .byId(row.job())
                    .map(job -> job.curve().levelFor(row.experience()))
                    .orElse(0);
            totals.merge(
                    row.player(),
                    new Row(row.player(), row.name(), level, row.experience()),
                    (was, adding) -> new Row(
                            was.player(),
                            was.name(),
                            was.level() + adding.level(),
                            was.experience() + adding.experience()));
        }
        return totals.values().stream()
                .sorted(java.util.Comparator.comparingInt(Row::level)
                        .thenComparingDouble(Row::experience)
                        .reversed())
                .limit(size)
                .toList();
    }

    public com.uxplima.uxmlib.scheduler.TaskHandle refreshEvery(Scheduler scheduler, Duration period) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(period, "period");
        return scheduler.asyncTimer(period, period, handle -> refresh());
    }

    private List<Row> rowsFor(Job job) {
        return repository.top(job.id(), size).stream()
                .map(row -> new Row(row.player(), row.name(), job.curve().levelFor(row.experience()), row.experience()))
                .toList();
    }
}
