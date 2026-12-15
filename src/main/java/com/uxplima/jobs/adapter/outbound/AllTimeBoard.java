package com.uxplima.jobs.adapter.outbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.jobs.adapter.inbound.command.Leaderboards;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;

public final class AllTimeBoard implements Snapshot {

    private final Supplier<Leaderboards> cache;
    private final Optional<JobId> job;

    public AllTimeBoard(Supplier<Leaderboards> cache, Optional<JobId> job) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.job = Objects.requireNonNull(job, "job");
    }

    @Override
    public List<Ranked> top(int limit) {
        return rows().stream()
                .limit(limit)
                .map(row -> new Ranked(row.player(), row.name().isEmpty() ? null : row.name(), row.level()))
                .toList();
    }

    @Override
    public Map<Long, Integer> countByScore() {
        Map<Long, Integer> counted = new HashMap<>();
        rows().forEach(row -> counted.merge((long) row.level(), 1, Integer::sum));
        return counted;
    }

    @Override
    public OptionalLong scoreOf(UUID player) {
        return rows().stream()
                .filter(row -> row.player().equals(player))
                .mapToLong(Leaderboards.Row::level)
                .findFirst();
    }

    private List<Leaderboards.Row> rows() {
        Leaderboards leaderboards = cache.get();
        return job.map(leaderboards::of).orElseGet(leaderboards::overall);
    }
}
