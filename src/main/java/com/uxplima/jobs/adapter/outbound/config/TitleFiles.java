package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.Titles;
import com.uxplima.uxmlib.config.HoconConfig;

public final class TitleFiles {

    private static final String TITLES = "titles";

    private TitleFiles() {}

    public static Titles load(Path file) {
        Objects.requireNonNull(file, "file");
        if (!Files.isRegularFile(file)) {
            return Titles.NONE;
        }
        Section root = Section.root(file, HoconConfig.load(file).root());
        root.allowOnly(java.util.List.of(TITLES));
        Section block = root.child(TITLES);
        Map<JobId, NavigableMap<Integer, Map<String, String>>> byJob = new LinkedHashMap<>();
        for (String job : block.keys()) {
            byJob.put(jobOf(block, job), levelsOf(block.child(job)));
        }
        return new Titles(byJob);
    }

    private static JobId jobOf(Section block, String written) {
        try {
            return JobId.of(written);
        } catch (IllegalArgumentException notAJobName) {
            throw block.refusing(written, notAJobName);
        }
    }

    private static NavigableMap<Integer, Map<String, String>> levelsOf(Section block) {
        NavigableMap<Integer, Map<String, String>> levels = new TreeMap<>();
        for (String written : block.keys()) {
            int level;
            try {
                level = Integer.parseInt(written.trim());
            } catch (NumberFormatException notALevel) {
                throw block.fail(written, "a title is written under the level it starts at", notALevel);
            }
            Section names = block.child(written);
            Map<String, String> perLanguage =
                    new LinkedHashMap<>(names.named(Titles.DEFAULT_LANGUAGE).orElse(Map.of()));
            if (perLanguage.isEmpty()) {
                names.selfString().ifPresent(plain -> perLanguage.put(Titles.DEFAULT_LANGUAGE, plain));
            }
            if (perLanguage.isEmpty()) {
                names.strings()
                        .forEach((tag, value) ->
                                perLanguage.put(tag.equals("default") ? Titles.DEFAULT_LANGUAGE : tag, value));
            }
            if (perLanguage.isEmpty()) {
                throw block.fail(written, "a title needs a name");
            }
            levels.put(level, Map.copyOf(perLanguage));
        }
        return levels;
    }
}
