package com.uxplima.jobs.domain;

import java.util.Objects;

public record Archive(JobId job, double experience, long leftAtMillis, int departures) {

    public Archive {
        Objects.requireNonNull(job, "job");
        if (!Double.isFinite(experience) || experience < 0) {
            throw new IllegalArgumentException("archived experience is zero or more, got: " + experience);
        }
        if (departures < 1) {
            throw new IllegalArgumentException("an archive is written on a departure, got: " + departures);
        }
    }

    public double experienceOnReturn(double keepFraction) {
        if (!(keepFraction > 0)) {
            return 0;
        }
        double kept = Math.min(1.0, keepFraction);
        return experience * Math.pow(kept, departures);
    }

    public boolean mayRejoinAt(long nowMillis, long cooldownMillis) {
        return nowMillis - leftAtMillis >= cooldownMillis;
    }
}
