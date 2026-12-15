package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record JobId(String value) implements Comparable<JobId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9_-]{1,32}");

    public JobId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "a job id holds lower-case letters, digits, hyphens and underscores only, got: " + value);
        }
    }

    public static JobId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new JobId(raw.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(JobId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
