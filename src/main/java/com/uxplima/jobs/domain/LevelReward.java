package com.uxplima.jobs.domain;

import java.util.List;
import java.util.Objects;

public record LevelReward(int level, String icon, List<String> requirements, List<String> actions, boolean automatic) {

    public LevelReward {
        Objects.requireNonNull(icon, "icon");
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        if (level < 1) {
            throw new IllegalArgumentException("a reward sits at level one or above, got: " + level);
        }
        if (actions.isEmpty()) {
            throw new IllegalArgumentException("the reward at level " + level + " does nothing");
        }
    }
}
