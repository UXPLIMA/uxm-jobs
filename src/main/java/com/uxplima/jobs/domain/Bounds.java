package com.uxplima.jobs.domain;

public record Bounds(double floor, double ceiling) {

    public static final Bounds NONE = new Bounds(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);

    public Bounds {
        if (Double.isNaN(floor) || Double.isNaN(ceiling)) {
            throw new IllegalArgumentException("a bound is a number, got: " + floor + " to " + ceiling);
        }
        if (floor > ceiling) {
            throw new IllegalArgumentException("a floor sits under its ceiling, got: " + floor + " over " + ceiling);
        }
    }

    public double clamp(double value) {
        return Math.min(ceiling, Math.max(floor, value));
    }

    public boolean clamps(double value) {
        return clamp(value) != value;
    }
}
