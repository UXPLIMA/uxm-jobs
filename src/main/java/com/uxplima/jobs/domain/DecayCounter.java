package com.uxplima.jobs.domain;

public record DecayCounter(int count, long updatedAtMillis) {

    public static DecayCounter fresh(long nowMillis) {
        return new DecayCounter(0, nowMillis);
    }

    public DecayCounter {
        if (count < 0) {
            throw new IllegalArgumentException("a count is zero or more, got: " + count);
        }
    }

    public DecayCounter recovered(long nowMillis, long recoveryMillis) {
        if (recoveryMillis <= 0 || count == 0) {
            return this;
        }
        long elapsed = nowMillis - updatedAtMillis;
        if (elapsed < recoveryMillis) {
            return this;
        }
        long steps = elapsed / recoveryMillis;
        int reduced = (int) Math.max(0, count - Math.min(count, steps));
        return new DecayCounter(reduced, updatedAtMillis + steps * recoveryMillis);
    }

    public DecayCounter counted(long nowMillis, long recoveryMillis) {
        DecayCounter now = recovered(nowMillis, recoveryMillis);
        return new DecayCounter(now.count + 1, nowMillis);
    }
}
