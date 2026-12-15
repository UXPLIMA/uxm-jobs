package com.uxplima.jobs.domain;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record ShopEntry(
        String id,
        Map<String, String> names,
        Map<String, String> descriptions,
        String icon,
        int order,
        double cost,
        Optional<JobId> job,
        int jobLevel,
        int totalLevel,
        String permission,
        int stock,
        List<String> actions) {

    public static final String DEFAULT_LANGUAGE = "";

    public ShopEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(job, "job");
        Objects.requireNonNull(permission, "permission");
        names = Map.copyOf(Objects.requireNonNull(names, "names"));
        descriptions = Map.copyOf(Objects.requireNonNull(descriptions, "descriptions"));
        actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        if (id.isBlank()) {
            throw new IllegalArgumentException("a shop line has a name");
        }
        if (order < 0) {
            throw new IllegalArgumentException("a shop line order is zero or more, got: " + order);
        }
        if (!Double.isFinite(cost) || cost < 0) {
            throw new IllegalArgumentException("a shop line costs zero or more points, got: " + cost);
        }
        if (jobLevel < 0 || totalLevel < 0) {
            throw new IllegalArgumentException("a level gate is zero or more");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("a stock count is zero or more, got: " + stock);
        }
        if (actions.isEmpty()) {
            throw new IllegalArgumentException("the shop line " + id + " does nothing when it is bought");
        }
    }

    public String nameIn(String languageTag) {
        Objects.requireNonNull(languageTag, "languageTag");
        return names.getOrDefault(languageTag.toLowerCase(Locale.ROOT), names.getOrDefault(DEFAULT_LANGUAGE, id));
    }

    public String descriptionIn(String languageTag) {
        Objects.requireNonNull(languageTag, "languageTag");
        return descriptions.getOrDefault(
                languageTag.toLowerCase(Locale.ROOT), descriptions.getOrDefault(DEFAULT_LANGUAGE, ""));
    }

    public boolean reachedBy(PlayerJobs held, Map<JobId, Job> catalogue) {
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(catalogue, "catalogue");
        if (held.totalLevel(catalogue) < totalLevel) {
            return false;
        }
        if (job.isEmpty()) {
            return true;
        }
        Job theJob = catalogue.get(job.get());
        if (theJob == null) {
            return false;
        }
        return held.in(job.get())
                .map(employment -> employment.levelOn(theJob.curve()) >= jobLevel)
                .orElse(jobLevel == 0);
    }

    public boolean hasPermission() {
        return !permission.isBlank();
    }

    public boolean inStockAfter(int owned) {
        return stock == 0 || owned < stock;
    }
}
