package com.uxplima.jobs.domain;

import java.util.Objects;

public record Employment(JobId job, double experience, long joinedAtMillis) {

    public Employment {
        Objects.requireNonNull(job, "job");
        if (!Double.isFinite(experience) || experience < 0) {
            throw new IllegalArgumentException("experience is a number of zero or more, got: " + experience);
        }
    }

    public static Employment fresh(JobId job, long atMillis) {
        return new Employment(job, 0, atMillis);
    }

    public int levelOn(LevelCurve curve) {
        return curve.levelFor(experience);
    }

    public Employment plus(double gained) {
        return new Employment(job, Math.max(0, experience + gained), joinedAtMillis);
    }

    public Employment at(double total) {
        return new Employment(job, Math.max(0, total), joinedAtMillis);
    }
}
