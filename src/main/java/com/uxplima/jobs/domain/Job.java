package com.uxplima.jobs.domain;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record Job(
        JobId id,
        Map<String, String> names,
        Map<String, String> descriptions,
        String icon,
        LevelCurve curve,
        NumericNodes levelCap,
        int seats,
        Formula joinCost,
        LeaveCost leaveCost,
        String currency,
        Map<Currency, Bounds> bounds,
        PriceTable prices,
        List<LevelReward> rewards,
        List<String> requirements) {

    public static final String DEFAULT_LANGUAGE = "";

    public Job {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(curve, "curve");
        Objects.requireNonNull(levelCap, "levelCap");
        Objects.requireNonNull(joinCost, "joinCost");
        Objects.requireNonNull(leaveCost, "leaveCost");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(prices, "prices");
        names = Map.copyOf(Objects.requireNonNull(names, "names"));
        descriptions = Map.copyOf(Objects.requireNonNull(descriptions, "descriptions"));
        bounds = Map.copyOf(Objects.requireNonNull(bounds, "bounds"));
        rewards = List.copyOf(Objects.requireNonNull(rewards, "rewards"));
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        if (!names.containsKey(DEFAULT_LANGUAGE)) {
            throw new IllegalArgumentException("the job " + id + " needs a name every language falls back to");
        }
        if (seats < 0) {
            throw new IllegalArgumentException("a seat count is zero or more, got: " + seats);
        }
    }

    public String nameIn(String languageTag) {
        return translated(names, languageTag);
    }

    public String descriptionIn(String languageTag) {
        return translated(descriptions, languageTag);
    }

    public boolean hasSeatLimit() {
        return seats > 0;
    }

    public Bounds boundsOf(Currency currency) {
        return bounds.getOrDefault(currency, Bounds.NONE);
    }

    public int levelCapFor(java.util.Collection<Double> heldCapNodes) {
        int wanted = levelCap.resolveCount(heldCapNodes);
        return Math.max(1, Math.min(curve.maximumLevel(), wanted));
    }

    public Optional<LevelReward> rewardAt(int level) {
        for (LevelReward reward : rewards) {
            if (reward.level() == level) {
                return Optional.of(reward);
            }
        }
        return Optional.empty();
    }

    public void validate() {
        joinCost.validate();
        leaveCost.validate();
        for (PricedAction action : prices.all()) {
            action.validate();
        }
    }

    public Map<Currency, Bounds> everyBound() {
        Map<Currency, Bounds> found = new EnumMap<>(Currency.class);
        for (PricedAction action : prices.all()) {
            for (Currency currency : action.wages().keySet()) {
                found.putIfAbsent(currency, boundsOf(currency));
            }
        }
        return found;
    }

    private static String translated(Map<String, String> values, String languageTag) {
        Objects.requireNonNull(languageTag, "languageTag");
        String tag = languageTag.toLowerCase(Locale.ROOT);
        String exact = values.get(tag);
        if (exact != null) {
            return exact;
        }
        int dash = tag.indexOf('-');
        if (dash > 0) {
            String base = values.get(tag.substring(0, dash));
            if (base != null) {
                return base;
            }
        }
        return values.getOrDefault(DEFAULT_LANGUAGE, "");
    }
}
