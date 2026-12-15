package com.uxplima.jobs.domain;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public sealed interface Booster permits Booster.ByPermission, Booster.Timed, Booster.Scheduled {

    Formula multiplier();

    Set<JobId> jobs();

    Set<Currency> currencies();

    default boolean covers(JobId job, Currency currency) {
        return (jobs().isEmpty() || jobs().contains(job))
                && (currencies().isEmpty() || currencies().contains(currency));
    }

    record ByPermission(String node, Formula multiplier, Set<JobId> jobs, Set<Currency> currencies) implements Booster {

        public ByPermission {
            Objects.requireNonNull(node, "node");
            Objects.requireNonNull(multiplier, "multiplier");
            jobs = Set.copyOf(Objects.requireNonNull(jobs, "jobs"));
            currencies = Set.copyOf(Objects.requireNonNull(currencies, "currencies"));
            if (node.isBlank()) {
                throw new IllegalArgumentException("a permission booster needs a node");
            }
        }
    }

    record Timed(
            String id,
            @Nullable UUID player,
            Formula multiplier,
            Set<JobId> jobs,
            Set<Currency> currencies,
            long expiresAtMillis)
            implements Booster {

        public Timed {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(multiplier, "multiplier");
            jobs = Set.copyOf(Objects.requireNonNull(jobs, "jobs"));
            currencies = Set.copyOf(Objects.requireNonNull(currencies, "currencies"));
        }

        public boolean isLive(long nowMillis) {
            return nowMillis < expiresAtMillis;
        }

        public boolean appliesTo(UUID candidate) {
            return player == null || player.equals(candidate);
        }
    }

    record Scheduled(
            String id,
            Formula multiplier,
            Set<JobId> jobs,
            Set<Currency> currencies,
            Set<DayOfWeek> days,
            LocalTime start,
            LocalTime end)
            implements Booster {

        public Scheduled {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(multiplier, "multiplier");
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(end, "end");
            jobs = Set.copyOf(Objects.requireNonNull(jobs, "jobs"));
            currencies = Set.copyOf(Objects.requireNonNull(currencies, "currencies"));
            days = Set.copyOf(Objects.requireNonNull(days, "days"));
            if (days.isEmpty()) {
                throw new IllegalArgumentException("a scheduled booster names at least one day: " + id);
            }
            if (start.equals(end)) {
                throw new IllegalArgumentException("a scheduled booster starts and ends at the same time: " + id);
            }
        }

        public boolean isLive(ZonedDateTime now) {
            Objects.requireNonNull(now, "now");
            LocalTime time = now.toLocalTime();
            if (end.isAfter(start)) {
                return days.contains(now.getDayOfWeek()) && !time.isBefore(start) && time.isBefore(end);
            }
            if (!time.isBefore(start)) {
                return days.contains(now.getDayOfWeek());
            }
            return time.isBefore(end) && days.contains(now.minusDays(1).getDayOfWeek());
        }
    }
}
