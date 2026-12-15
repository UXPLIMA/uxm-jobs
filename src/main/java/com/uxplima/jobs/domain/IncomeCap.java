package com.uxplima.jobs.domain;

public record IncomeCap(double cap, double softness) {

    public static final IncomeCap NONE = new IncomeCap(0, 1);

    public IncomeCap {
        if (!Double.isFinite(cap)) {
            throw new IllegalArgumentException("a cap is a number, got: " + cap);
        }
        if (!(softness > 0) || !Double.isFinite(softness)) {
            throw new IllegalArgumentException("a softness is above zero, got: " + softness);
        }
    }

    public boolean applies() {
        return cap > 0;
    }

    public double granted(double earnedInWindow, double amount) {
        if (!applies() || amount <= 0) {
            return amount;
        }
        double before = Math.max(0, earnedInWindow);
        return paidUpTo(before + amount) - paidUpTo(before);
    }

    private double paidUpTo(double gross) {
        if (gross <= cap) {
            return gross;
        }
        return cap + cap * softness * Math.log1p((gross - cap) / (cap * softness));
    }

    public double factorAt(double earnedInWindow) {
        if (!applies() || earnedInWindow <= cap) {
            return 1.0;
        }
        return 1.0 / (1.0 + (earnedInWindow - cap) / (cap * softness));
    }

    public double remaining(double earnedInWindow) {
        return applies() ? Math.max(0, cap - earnedInWindow) : Double.POSITIVE_INFINITY;
    }
}
