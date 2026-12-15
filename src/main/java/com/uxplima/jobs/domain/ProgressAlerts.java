package com.uxplima.jobs.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

public record ProgressAlerts(List<Milestone> milestones) {

    private static final ProgressAlerts NONE = new ProgressAlerts(List.of());

    public ProgressAlerts {
        Objects.requireNonNull(milestones, "milestones");
        List<Milestone> sorted = new ArrayList<>(milestones);
        sorted.sort(Comparator.comparingDouble(Milestone::fraction));
        TreeSet<Double> seen = new TreeSet<>();
        for (Milestone milestone : sorted) {
            if (!seen.add(milestone.fraction())) {
                throw new IllegalArgumentException(
                        "two milestones sit at " + milestone.fraction() + ", so which one fires is the file order");
            }
        }
        milestones = List.copyOf(sorted);
    }

    public static ProgressAlerts none() {
        return NONE;
    }

    public List<Milestone> crossed(double before, double after) {
        if (milestones.isEmpty() || after <= before) {
            return List.of();
        }
        List<Milestone> hit = new ArrayList<>();
        for (Milestone milestone : milestones) {
            if (milestone.fraction() > before && milestone.fraction() <= after) {
                hit.add(milestone);
            }
        }
        return List.copyOf(hit);
    }

    public boolean applies() {
        return !milestones.isEmpty();
    }

    public record Milestone(double fraction, List<String> actions) {

        public Milestone {
            if (!Double.isFinite(fraction) || fraction <= 0 || fraction > 1) {
                throw new IllegalArgumentException("a milestone sits above zero and at or below one, got: " + fraction);
            }
            actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
            if (actions.isEmpty()) {
                throw new IllegalArgumentException("the milestone at " + fraction + " does nothing");
            }
        }
    }
}
