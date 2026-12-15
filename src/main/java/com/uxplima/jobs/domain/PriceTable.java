package com.uxplima.jobs.domain;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class PriceTable {

    public static final PriceTable EMPTY = new PriceTable(List.of());

    private final List<PricedAction> ordered;
    private final Map<ActionType, Map<String, PricedAction>> index;

    private PriceTable(List<PricedAction> actions) {
        this.ordered = List.copyOf(actions);
        Map<ActionType, Map<String, PricedAction>> built = new EnumMap<>(ActionType.class);
        for (PricedAction action : ordered) {
            Map<String, PricedAction> targets = built.computeIfAbsent(action.type(), type -> new HashMap<>());
            if (targets.putIfAbsent(action.target(), action) != null) {
                throw new IllegalArgumentException("the row " + action.key() + " is priced twice");
            }
        }
        Map<ActionType, Map<String, PricedAction>> frozen = new EnumMap<>(ActionType.class);
        built.forEach((type, targets) -> frozen.put(type, Map.copyOf(targets)));
        this.index = Map.copyOf(frozen);
    }

    public static PriceTable of(List<PricedAction> actions) {
        Objects.requireNonNull(actions, "actions");
        return actions.isEmpty() ? EMPTY : new PriceTable(actions);
    }

    public Optional<PricedAction> find(ActionType type, String target) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(target, "target");
        Map<String, PricedAction> targets = index.get(type);
        if (targets == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(targets.get(target.toLowerCase(Locale.ROOT)));
    }

    public boolean prices(ActionType type) {
        return index.containsKey(type);
    }

    public List<PricedAction> all() {
        return ordered;
    }

    public List<PricedAction> of(ActionType type) {
        List<PricedAction> found = new ArrayList<>();
        for (PricedAction action : ordered) {
            if (action.type() == type) {
                found.add(action);
            }
        }
        return List.copyOf(found);
    }
}
