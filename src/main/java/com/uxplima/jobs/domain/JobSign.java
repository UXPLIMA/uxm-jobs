package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public record JobSign(BlockRef block, Kind kind, JobId job, int rank) {

    public enum Kind {
        JOIN("join"),

        TOP("top");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Optional<Kind> byId(String raw) {
            String wanted = raw.trim().toLowerCase(Locale.ROOT);
            for (Kind kind : values()) {
                if (kind.id.equals(wanted)) {
                    return Optional.of(kind);
                }
            }
            return Optional.empty();
        }
    }

    public JobSign {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(job, "job");
        if (rank < 1) {
            throw new IllegalArgumentException("a sign shows a place from one, got: " + rank);
        }
        if (kind == Kind.JOIN && rank != 1) {
            throw new IllegalArgumentException("a join sign shows no place, got: " + rank);
        }
    }

    public static JobSign join(BlockRef block, JobId job) {
        return new JobSign(block, Kind.JOIN, job, 1);
    }

    public static JobSign top(BlockRef block, JobId job, int rank) {
        return new JobSign(block, Kind.TOP, job, rank);
    }
}
