package com.uxplima.jobs.domain;

import java.util.Objects;

public final class LevelCurve {

    public static final int LEVEL_LIMIT = 10_000;

    private final CurveShape shape;
    private final int maximumLevel;

    private final double[] totals;

    private LevelCurve(CurveShape shape, int maximumLevel) {
        this.shape = Objects.requireNonNull(shape, "shape");
        if (maximumLevel < 1 || maximumLevel > LEVEL_LIMIT) {
            throw new IllegalArgumentException(
                    "a maximum level is between 1 and " + LEVEL_LIMIT + ", got: " + maximumLevel);
        }
        this.maximumLevel = maximumLevel;
        this.totals = new double[maximumLevel + 1];
        for (int level = 2; level <= maximumLevel; level++) {
            double cost = shape.costOf(level - 1);
            if (!Double.isFinite(cost) || cost < 0) {
                throw new IllegalArgumentException("level " + (level - 1) + " costs " + cost);
            }
            totals[level] = totals[level - 1] + cost;
        }
    }

    public static LevelCurve of(CurveShape shape, int maximumLevel) {
        return new LevelCurve(shape, maximumLevel);
    }

    public CurveShape shape() {
        return shape;
    }

    public int maximumLevel() {
        return maximumLevel;
    }

    public double costOf(int level) {
        if (level < 1 || level >= maximumLevel) {
            return 0;
        }
        return totals[level + 1] - totals[level];
    }

    public double totalFor(int level) {
        if (level <= 1) {
            return 0;
        }
        return totals[Math.min(level, maximumLevel)];
    }

    public int levelFor(double total) {
        if (!(total > 0)) {
            return 1;
        }
        int low = 1;
        int high = maximumLevel;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (totals[middle] <= total) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }

    public double progressAt(double total) {
        int level = levelFor(total);
        if (level >= maximumLevel) {
            return 1.0;
        }
        double cost = costOf(level);
        if (!(cost > 0)) {
            return 1.0;
        }
        return Math.min(1.0, Math.max(0.0, (total - totalFor(level)) / cost));
    }

    public double remainingAt(double total) {
        int level = levelFor(total);
        if (level >= maximumLevel) {
            return 0;
        }
        return Math.max(0, totalFor(level + 1) - total);
    }
}
