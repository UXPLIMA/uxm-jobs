package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

public record Titles(Map<JobId, NavigableMap<Integer, Map<String, String>>> byJob) {

    public static final String DEFAULT_LANGUAGE = "";

    public static final String EVERY_JOB = "default";

    public static final Titles NONE = new Titles(Map.of());

    public Titles {
        Objects.requireNonNull(byJob, "byJob");
        Map<JobId, NavigableMap<Integer, Map<String, String>>> copy = new java.util.LinkedHashMap<>();
        byJob.forEach((job, levels) -> {
            NavigableMap<Integer, Map<String, String>> frozen = new TreeMap<>();
            levels.forEach((level, names) -> frozen.put(level, Map.copyOf(names)));
            copy.put(job, java.util.Collections.unmodifiableNavigableMap(frozen));
        });
        byJob = Map.copyOf(copy);
    }

    public Optional<String> at(JobId job, int level, String languageTag) {
        Objects.requireNonNull(job, "job");
        Objects.requireNonNull(languageTag, "languageTag");
        Optional<String> own = lookUp(Optional.ofNullable(byJob.get(job)), level, languageTag);
        return own.isPresent() ? own : lookUp(Optional.ofNullable(byJob.get(sharedKey())), level, languageTag);
    }

    public boolean isEmpty() {
        return byJob.isEmpty();
    }

    private static JobId sharedKey() {
        return JobId.of(EVERY_JOB);
    }

    private static Optional<String> lookUp(
            Optional<NavigableMap<Integer, Map<String, String>>> levels, int level, String languageTag) {
        if (levels.isEmpty()) {
            return Optional.empty();
        }
        Map.Entry<Integer, Map<String, String>> entry = levels.get().floorEntry(level);
        if (entry == null) {
            return Optional.empty();
        }
        Map<String, String> names = entry.getValue();
        String tag = languageTag.toLowerCase(Locale.ROOT);
        String exact = names.get(tag);
        if (exact != null) {
            return Optional.of(exact);
        }
        int dash = tag.indexOf('-');
        if (dash > 0) {
            String base = names.get(tag.substring(0, dash));
            if (base != null) {
                return Optional.of(base);
            }
        }
        return Optional.ofNullable(names.get(DEFAULT_LANGUAGE));
    }
}
