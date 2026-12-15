package com.uxplima.jobs.domain;

public sealed interface CurveShape permits CurveShape.Linear, CurveShape.Geometric {

    double costOf(int level);

    String id();

    record Linear(double base, double step) implements CurveShape {

        public Linear {
            if (!(base > 0)) {
                throw new IllegalArgumentException("a linear curve needs a positive base, got: " + base);
            }
            if (!Double.isFinite(step) || step < 0) {
                throw new IllegalArgumentException("a linear step is zero or more, got: " + step);
            }
        }

        @Override
        public double costOf(int level) {
            return base + step * (level - 1);
        }

        @Override
        public String id() {
            return "linear";
        }
    }

    record Geometric(double base, double factor) implements CurveShape {

        public Geometric {
            if (!(base > 0)) {
                throw new IllegalArgumentException("a geometric curve needs a positive base, got: " + base);
            }
            if (!(factor >= 1.0) || !Double.isFinite(factor)) {
                throw new IllegalArgumentException("a geometric factor is one or more, got: " + factor);
            }
        }

        @Override
        public double costOf(int level) {
            return base * Math.pow(factor, level - 1);
        }

        @Override
        public String id() {
            return "geometric";
        }
    }
}
