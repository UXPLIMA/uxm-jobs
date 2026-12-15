package com.uxplima.jobs.domain;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record PricedAction(
        ActionType type, String target, Map<Currency, Formula> wages, int fromLevel, int untilLevel, int softLimit) {

    public PricedAction {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(wages, "wages");
        if (target.isBlank()) {
            throw new IllegalArgumentException("a priced action needs a target");
        }
        target = target.trim().toLowerCase(Locale.ROOT);
        wages = Map.copyOf(wages);
        if (wages.isEmpty()) {
            throw new IllegalArgumentException(
                    "a priced action pays in at least one currency: " + type.id() + " " + target);
        }
        if (fromLevel < 1) {
            throw new IllegalArgumentException("from-level is one or more, got: " + fromLevel);
        }
        if (untilLevel != 0 && untilLevel < fromLevel) {
            throw new IllegalArgumentException("until-level sits above from-level, got: " + untilLevel);
        }
        if (softLimit < 0) {
            throw new IllegalArgumentException("a soft limit is zero or more, got: " + softLimit);
        }
    }

    public String key() {
        return type.id() + ":" + target;
    }

    public boolean appliesAt(int level) {
        return level >= fromLevel && (untilLevel == 0 || level <= untilLevel);
    }

    public int payLevel(int level) {
        return softLimit > 0 ? Math.min(level, softLimit) : level;
    }

    public Optional<Formula> wage(Currency currency) {
        return Optional.ofNullable(wages.get(currency));
    }

    public void validate() {
        for (Formula formula : wages.values()) {
            formula.validate();
        }
    }

    public static PricedAction of(ActionType type, String target, Currency currency, Formula wage) {
        Map<Currency, Formula> wages = new EnumMap<>(Currency.class);
        wages.put(currency, wage);
        return new PricedAction(type, target, wages, 1, 0, 0);
    }
}
