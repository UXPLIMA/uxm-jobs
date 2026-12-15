package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Formula;
import com.uxplima.jobs.domain.FormulaException;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.config.HoconConfig;

public final class BoosterFiles {

    private BoosterFiles() {}

    public static List<Booster.ByPermission> permissionBoosters(Path file) {
        Objects.requireNonNull(file, "file");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        Section root = Section.root(file, HoconConfig.load(file).root());
        Section block = root.child("permission");
        List<Booster.ByPermission> found = new ArrayList<>();
        for (String name : block.keys()) {
            Section entry = block.child(name);
            entry.allowOnly(Keys.BOOSTER);
            try {
                found.add(new Booster.ByPermission(
                        entry.requiredString("node"), formula(entry, "multiplier"), jobs(entry), currencies(entry)));
            } catch (IllegalArgumentException impossible) {
                throw entry.refusing(impossible);
            }
        }
        return List.copyOf(found);
    }

    public static String combineRule(Path file) {
        Objects.requireNonNull(file, "file");
        return HoconConfig.load(file).getString("combine", "highest");
    }

    public static List<Booster.Scheduled> scheduled(Path file) {
        Objects.requireNonNull(file, "file");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        Section root = Section.root(file, HoconConfig.load(file).root());
        Section block = root.child("boosters");
        List<Booster.Scheduled> found = new ArrayList<>();
        for (String name : block.keys()) {
            Section entry = block.child(name);
            entry.allowOnly(withEnabled());
            if (!entry.flag("enabled", true)) {
                continue;
            }
            try {
                found.add(new Booster.Scheduled(
                        name,
                        formula(entry, "multiplier"),
                        jobs(entry),
                        currencies(entry),
                        days(entry),
                        time(entry, "start"),
                        time(entry, "end")));
            } catch (IllegalArgumentException impossible) {
                throw entry.refusing(impossible);
            }
        }
        return List.copyOf(found);
    }

    private static List<String> withEnabled() {
        List<String> keys = new ArrayList<>(Keys.SCHEDULED_BOOSTER);
        keys.add("enabled");
        keys.add("broadcast");
        return List.copyOf(keys);
    }

    private static Set<JobId> jobs(Section entry) {
        Set<JobId> found = new TreeSet<>();
        for (String word : entry.lines("jobs")) {
            found.add(JobId.of(word));
        }
        return found;
    }

    private static Set<Currency> currencies(Section entry) {
        Set<Currency> found = EnumSet.noneOf(Currency.class);
        for (String word : entry.lines("currencies")) {
            found.add(Currency.byId(word).orElseThrow(() -> entry.fail("currencies", "no currency is called " + word)));
        }
        return found;
    }

    private static Set<DayOfWeek> days(Section entry) {
        Set<DayOfWeek> found = new LinkedHashSet<>();
        for (String word : entry.lines("days")) {
            try {
                found.add(DayOfWeek.valueOf(word.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException notADay) {
                throw entry.fail("days", "no day is called " + word, notADay);
            }
        }
        return found;
    }

    private static LocalTime time(Section entry, String key) {
        String written = entry.requiredString(key);
        try {
            return LocalTime.parse(written.trim());
        } catch (DateTimeParseException notATime) {
            throw entry.fail(key, "a time is written as 19:00, and the file writes " + written, notATime);
        }
    }

    private static Formula formula(Section entry, String key) {
        String source = entry.requiredString(key);
        try {
            Formula formula = Formula.of(source);
            formula.validate();
            return formula;
        } catch (FormulaException malformed) {
            throw entry.refusing(key, malformed);
        }
    }
}
