package com.uxplima.jobs.domain;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;

public record LeaveCost(Formula fallback, Map<String, Formula> byNode) {

    public LeaveCost {
        Objects.requireNonNull(fallback, "fallback");
        byNode = Map.copyOf(Objects.requireNonNull(byNode, "byNode"));
    }

    public static LeaveCost free() {
        return new LeaveCost(Formula.constant(0), Map.of());
    }

    public double resolve(Collection<String> heldNodes, Variables variables) {
        Objects.requireNonNull(heldNodes, "heldNodes");
        double cheapest = fallback.evaluate(variables);
        for (String node : heldNodes) {
            Formula override = byNode.get(node);
            if (override == null) {
                continue;
            }
            cheapest = Math.min(cheapest, override.evaluate(variables));
        }
        return Math.max(0, cheapest);
    }

    public void validate() {
        fallback.validate();
        byNode.values().forEach(Formula::validate);
    }
}
