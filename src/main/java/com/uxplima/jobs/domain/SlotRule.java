package com.uxplima.jobs.domain;

import java.util.Collection;
import java.util.Objects;

public record SlotRule(NumericNodes nodes) {

    public SlotRule {
        Objects.requireNonNull(nodes, "nodes");
        if (nodes.pick() != NumericNodes.Pick.HIGHEST) {
            throw new IllegalArgumentException("a slot node raises the limit, so the highest held number wins");
        }
    }

    public int limitFor(Collection<Double> heldNodes) {
        return Math.max(0, nodes.resolveCount(heldNodes));
    }

    public boolean hasRoom(int used, Collection<Double> heldNodes) {
        return used < limitFor(heldNodes);
    }
}
