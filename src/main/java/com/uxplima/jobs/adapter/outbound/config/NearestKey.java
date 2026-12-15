package com.uxplima.jobs.adapter.outbound.config;

import java.util.Collection;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

final class NearestKey {

    private static final int LIMIT = 4;

    private NearestKey() {}

    static Optional<String> of(String typed, Collection<String> valid) {
        Objects.requireNonNull(typed, "typed");
        Objects.requireNonNull(valid, "valid");
        String wanted = typed.toLowerCase(Locale.ROOT);
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String candidate : valid) {
            int distance = distance(wanted, candidate.toLowerCase(Locale.ROOT));
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best != null && bestDistance <= Math.min(LIMIT, Math.max(1, wanted.length() / 2))
                ? Optional.of(best)
                : Optional.empty();
    }

    private static int distance(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int column = 0; column <= right.length(); column++) {
            previous[column] = column;
        }
        for (int row = 1; row <= left.length(); row++) {
            current[0] = row;
            for (int column = 1; column <= right.length(); column++) {
                int substitution = previous[column - 1] + (left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1);
                current[column] = Math.min(substitution, Math.min(previous[column] + 1, current[column - 1] + 1));
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }
}
