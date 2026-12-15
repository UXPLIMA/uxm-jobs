package com.uxplima.jobs.domain;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

public record PlayerJobs(Map<JobId, Employment> employments, Map<JobId, Archive> archives, double points) {

    public static final PlayerJobs NONE = new PlayerJobs(Map.of(), Map.of(), 0);

    public PlayerJobs {
        employments = Map.copyOf(Objects.requireNonNull(employments, "employments"));
        archives = Map.copyOf(Objects.requireNonNull(archives, "archives"));
        if (!Double.isFinite(points) || points < 0) {
            throw new IllegalArgumentException("a points balance is zero or more, got: " + points);
        }
    }

    public int held() {
        return employments.size();
    }

    public boolean holds(JobId job) {
        return employments.containsKey(job);
    }

    public Optional<Employment> in(JobId job) {
        return Optional.ofNullable(employments.get(job));
    }

    public Optional<Archive> archived(JobId job) {
        return Optional.ofNullable(archives.get(job));
    }

    public PlayerJobs with(Employment employment) {
        Objects.requireNonNull(employment, "employment");
        Map<JobId, Employment> next = new TreeMap<>(employments);
        next.put(employment.job(), employment);
        return new PlayerJobs(next, archives, points);
    }

    public PlayerJobs without(JobId job, long atMillis) {
        Objects.requireNonNull(job, "job");
        Employment held = employments.get(job);
        if (held == null) {
            return this;
        }
        Map<JobId, Employment> nextHeld = new TreeMap<>(employments);
        nextHeld.remove(job);
        Map<JobId, Archive> nextArchives = new LinkedHashMap<>(archives);
        int departures = archived(job).map(Archive::departures).orElse(0) + 1;
        nextArchives.put(job, new Archive(job, held.experience(), atMillis, departures));
        return new PlayerJobs(nextHeld, nextArchives, points);
    }

    public PlayerJobs withPoints(double balance) {
        return new PlayerJobs(employments, archives, Math.max(0, balance));
    }

    public int totalLevel(Map<JobId, Job> catalogue) {
        Objects.requireNonNull(catalogue, "catalogue");
        int total = 0;
        for (Employment employment : employments.values()) {
            Job job = catalogue.get(employment.job());
            if (job != null) {
                total += employment.levelOn(job.curve());
            }
        }
        return total;
    }
}
