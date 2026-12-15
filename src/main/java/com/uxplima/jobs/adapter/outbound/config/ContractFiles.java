package com.uxplima.jobs.adapter.outbound.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.Formula;
import com.uxplima.jobs.domain.FormulaException;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.Shift;
import com.uxplima.uxmlib.config.HoconConfig;

public final class ContractFiles {

    private static final String TIME_SHAPE = "19:00";

    private ContractFiles() {}

    public static Map<String, Contract> loadAll(Path folder) {
        return loadAll(folder, CurrencyCheck.none());
    }

    public static Map<String, Contract> loadAll(Path folder, CurrencyCheck currencies) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(currencies, "currencies");
        if (!Files.isDirectory(folder)) {
            return Map.of();
        }
        Map<String, Contract> found = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file :
                    files.filter(ContractFiles::isContractFile).sorted().toList()) {
                Contract contract = load(file, currencies);
                if (found.putIfAbsent(contract.id(), contract) != null) {
                    throw new ConfigException(file, "", "two files describe the contract " + contract.id());
                }
            }
        } catch (IOException unreadable) {
            throw new ConfigException(folder, "", "the contracts folder could not be read", unreadable);
        }
        return Map.copyOf(found);
    }

    public static Contract load(Path file) {
        return load(file, CurrencyCheck.none());
    }

    public static Contract load(Path file, CurrencyCheck currencies) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(currencies, "currencies");
        String name = file.getFileName().toString();
        String id = name.substring(0, name.length() - JobFiles.SUFFIX.length()).toLowerCase(Locale.ROOT);
        Section root = Section.root(file, HoconConfig.load(file).root());
        root.allowOnly(Keys.CONTRACT);
        Contract contract = read(id, root);
        contract.validate();
        new ChargeableFile(file, currencies)
                .currency("currency", contract.currency())
                .requirements("requirements", contract.requirements())
                .orFail();
        return contract;
    }

    private static boolean isContractFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(JobFiles.SUFFIX);
    }

    private static Contract read(String id, Section root) {
        JobId job;
        try {
            job = JobId.of(root.requiredString("job"));
        } catch (IllegalArgumentException notAJobName) {
            throw root.refusing("job", notAJobName);
        }
        try {
            return new Contract(
                    id,
                    job,
                    translations(root.child("name"), id),
                    translations(root.child("description"), ""),
                    root.string("icon", "paper"),
                    formula(root, "cost", "0"),
                    root.string("currency", ""),
                    (long) (root.number("duration-hours", 168) * 3_600_000L),
                    root.count("slots", 0),
                    root.lines("requirements"),
                    (long) (root.number("cancel-cooldown-minutes", 60) * 60_000L),
                    shift(root.child("working-hours")),
                    formula(root, "in-shift", "1"),
                    formula(root, "out-of-shift", "1"),
                    promotion(root.child("promotion")));
        } catch (IllegalArgumentException impossible) {
            throw root.refusing(impossible);
        }
    }

    private static Map<String, String> translations(Section block, String fallback) {
        Optional<Map<String, String>> named = block.named(Contract.DEFAULT_LANGUAGE);
        if (named.isPresent()) {
            return named.get();
        }
        Map<String, String> found = new LinkedHashMap<>();
        Optional<String> plain = block.selfString();
        if (plain.isPresent()) {
            found.put(Contract.DEFAULT_LANGUAGE, plain.get());
            return Map.copyOf(found);
        }
        block.strings()
                .forEach((tag, value) -> found.put(tag.equals("default") ? Contract.DEFAULT_LANGUAGE : tag, value));
        found.putIfAbsent(Contract.DEFAULT_LANGUAGE, fallback);
        return Map.copyOf(found);
    }

    private static Shift shift(Section block) {
        if (!block.exists()) {
            return Shift.ALWAYS;
        }
        block.allowOnly(dayWords());
        Map<DayOfWeek, List<Shift.Window>> hours = new EnumMap<>(DayOfWeek.class);
        for (String word : block.keys()) {
            DayOfWeek day = DayOfWeek.valueOf(word.toUpperCase(Locale.ROOT));
            List<Shift.Window> windows = new ArrayList<>();
            for (String written : block.lines(word)) {
                windows.add(window(block, word, written));
            }
            if (windows.isEmpty()) {
                throw block.fail(word, "a day names at least one window, written as " + TIME_SHAPE + "-22:00");
            }
            hours.put(day, windows);
        }
        return new Shift(hours);
    }

    private static Shift.Window window(Section block, String key, String written) {
        String[] halves = written.split("-", 2);
        if (halves.length != 2) {
            throw block.fail(key, "a window is written as " + TIME_SHAPE + "-22:00, and the file writes " + written);
        }
        try {
            return new Shift.Window(LocalTime.parse(halves[0].trim()), LocalTime.parse(halves[1].trim()));
        } catch (DateTimeParseException notATime) {
            throw block.fail(key, "a time is written as " + TIME_SHAPE + ", and the file writes " + written, notATime);
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(key, impossible);
        }
    }

    private static Contract.Promotion promotion(Section block) {
        if (!block.exists()) {
            return Contract.Promotion.NONE;
        }
        block.allowOnly(Keys.PROMOTION);
        try {
            return new Contract.Promotion(
                    block.number("goal", 0),
                    (long) (block.number("deadline-hours", 72) * 3_600_000L),
                    block.lines("success"),
                    block.lines("failure"));
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static Formula formula(Section block, String key, String fallback) {
        String source = block.string(key, fallback);
        try {
            Formula formula = Formula.of(source);
            formula.validate();
            return formula;
        } catch (FormulaException malformed) {
            throw block.refusing(key, malformed);
        }
    }

    private static List<String> dayWords() {
        List<String> words = new ArrayList<>();
        for (DayOfWeek day : DayOfWeek.values()) {
            words.add(day.name().toLowerCase(Locale.ROOT));
        }
        return List.copyOf(words);
    }
}
