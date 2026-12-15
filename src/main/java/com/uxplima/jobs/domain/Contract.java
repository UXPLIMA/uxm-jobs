package com.uxplima.jobs.domain;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record Contract(
        String id,
        JobId job,
        Map<String, String> names,
        Map<String, String> descriptions,
        String icon,
        Formula cost,
        String currency,
        long durationMillis,
        int slots,
        List<String> requirements,
        long cancelCooldownMillis,
        Shift shift,
        Formula inShift,
        Formula outOfShift,
        Promotion promotion) {

    public static final String DEFAULT_LANGUAGE = "";

    public Contract {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(job, "job");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(shift, "shift");
        Objects.requireNonNull(inShift, "inShift");
        Objects.requireNonNull(outOfShift, "outOfShift");
        Objects.requireNonNull(promotion, "promotion");
        names = Map.copyOf(Objects.requireNonNull(names, "names"));
        descriptions = Map.copyOf(Objects.requireNonNull(descriptions, "descriptions"));
        requirements = List.copyOf(Objects.requireNonNull(requirements, "requirements"));
        if (id.isBlank()) {
            throw new IllegalArgumentException("a contract has a name");
        }
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("a contract runs for longer than nothing, got: " + durationMillis);
        }
        if (slots < 0) {
            throw new IllegalArgumentException("a contract slot count is zero or more, got: " + slots);
        }
        if (cancelCooldownMillis < 0) {
            throw new IllegalArgumentException("a cancel cooldown is zero or more, got: " + cancelCooldownMillis);
        }
    }

    public String nameIn(String languageTag) {
        Objects.requireNonNull(languageTag, "languageTag");
        String tag = languageTag.toLowerCase(java.util.Locale.ROOT);
        String exact = names.get(tag);
        if (exact != null) {
            return exact;
        }
        int dash = tag.indexOf('-');
        if (dash > 0) {
            String base = names.get(tag.substring(0, dash));
            if (base != null) {
                return base;
            }
        }
        return names.getOrDefault(DEFAULT_LANGUAGE, id);
    }

    public String descriptionIn(String languageTag) {
        return descriptions.getOrDefault(
                languageTag.toLowerCase(java.util.Locale.ROOT), descriptions.getOrDefault(DEFAULT_LANGUAGE, ""));
    }

    public boolean hasSlotLimit() {
        return slots > 0;
    }

    public double multiplierAt(java.time.ZonedDateTime now, Variables variables) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(variables, "variables");
        Formula chosen = shift.isWorking(now) ? inShift : outOfShift;
        return Math.max(0, chosen.evaluate(variables));
    }

    public void validate() {
        cost.validate();
        inShift.validate();
        outOfShift.validate();
        promotion.validate();
    }

    public record Promotion(double goal, long deadlineMillis, List<String> success, List<String> failure) {

        public static final Promotion NONE = new Promotion(0, 0, List.of(), List.of());

        public Promotion {
            success = List.copyOf(Objects.requireNonNull(success, "success"));
            failure = List.copyOf(Objects.requireNonNull(failure, "failure"));
            if (!Double.isFinite(goal) || goal < 0) {
                throw new IllegalArgumentException("a promotion goal is zero or more, got: " + goal);
            }
            if (deadlineMillis < 0) {
                throw new IllegalArgumentException("a promotion deadline is zero or more, got: " + deadlineMillis);
            }
        }

        public boolean applies() {
            return goal > 0;
        }

        void validate() {}
    }
}
