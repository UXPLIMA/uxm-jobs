package com.uxplima.jobs.adapter.outbound.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.Bounds;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.CurveShape;
import com.uxplima.jobs.domain.Formula;
import com.uxplima.jobs.domain.FormulaException;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.LeaveCost;
import com.uxplima.jobs.domain.LevelCurve;
import com.uxplima.jobs.domain.LevelReward;
import com.uxplima.jobs.domain.NumericNodes;
import com.uxplima.jobs.domain.PriceTable;
import com.uxplima.jobs.domain.PricedAction;
import com.uxplima.uxmlib.config.HoconConfig;

public final class JobFiles {

    public static final String SUFFIX = ".conf";

    private JobFiles() {}

    public static Map<JobId, Job> loadAll(Path folder) {
        return loadAll(folder, CurrencyCheck.none());
    }

    public static Map<JobId, Job> loadAll(Path folder, CurrencyCheck currencies) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(currencies, "currencies");
        if (!Files.isDirectory(folder)) {
            return Map.of();
        }
        Map<JobId, Job> found = new TreeMap<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(JobFiles::isJobFile).sorted().toList()) {
                Job job = load(file, currencies);
                if (found.putIfAbsent(job.id(), job) != null) {
                    throw new ConfigException(file, "", "two files describe the job " + job.id());
                }
            }
        } catch (IOException unreadable) {
            throw new ConfigException(folder, "", "the jobs folder could not be read", unreadable);
        }
        return Map.copyOf(found);
    }

    public static Job load(Path file) {
        return load(file, CurrencyCheck.none());
    }

    public static Job load(Path file, CurrencyCheck currencies) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(currencies, "currencies");
        String stem = file.getFileName().toString();
        stem = stem.substring(0, stem.length() - SUFFIX.length());
        JobId id;
        try {
            id = JobId.of(stem);
        } catch (IllegalArgumentException badName) {
            throw new ConfigException(file, "", "a job file is named after its job: " + badName.getMessage());
        }
        Section root = Section.root(file, HoconConfig.load(file).root());
        root.allowOnly(Keys.JOB);
        Job job = read(id, root);
        job.validate();
        chargeable(file, job, currencies);
        return job;
    }

    private static void chargeable(Path file, Job job, CurrencyCheck currencies) {
        ChargeableFile check = new ChargeableFile(file, currencies)
                .currency("currency", job.currency())
                .requirements("requirements", job.requirements());
        for (LevelReward reward : job.rewards()) {
            String where = "rewards." + reward.level() + ".";
            check.requirements(where + "requirements", reward.requirements())
                    .actions(where + "actions", reward.actions());
        }
        check.orFail();
    }

    private static boolean isJobFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(SUFFIX);
    }

    private static Job read(JobId id, Section root) {
        LevelCurve curve = curve(root.child("curve"));
        return new Job(
                id,
                translations(root.child("name"), root, "name"),
                translations(root.child("description"), root, "description"),
                root.requiredString("icon"),
                curve,
                numericNodes(root.child("level-cap"), "uxmjobs.level-cap." + id + ".", curve.maximumLevel()),
                root.count("seats", 0),
                formula(root, "join-cost", "0"),
                leaveCost(root.child("leave-cost")),
                root.string("currency", ""),
                bounds(root.child("bounds")),
                prices(root.child("actions")),
                rewards(root.child("rewards")),
                root.lines("requirements"));
    }

    private static Map<String, String> translations(Section block, Section parent, String key) {
        Optional<Map<String, String>> named = block.named(Job.DEFAULT_LANGUAGE);
        if (named.isPresent()) {
            return named.get();
        }
        Optional<String> plain = block.selfString();
        if (plain.isPresent()) {
            return Map.of(Job.DEFAULT_LANGUAGE, plain.get());
        }
        if (!block.exists()) {
            return key.equals("name") ? Map.of() : Map.of(Job.DEFAULT_LANGUAGE, "");
        }
        Map<String, String> found = new LinkedHashMap<>();
        block.strings().forEach((tag, value) -> found.put(shared(tag) ? Job.DEFAULT_LANGUAGE : tag, value));
        if (!found.containsKey(Job.DEFAULT_LANGUAGE)) {
            throw parent.fail(key, "a value every other language falls back to is written under 'default'");
        }
        return Map.copyOf(found);
    }

    private static boolean shared(String tag) {
        return tag.equals("default");
    }

    private static LevelCurve curve(Section block) {
        block.allowOnly(Keys.CURVE);
        String shape = block.string("shape", "geometric").toLowerCase(Locale.ROOT);
        int maximum = block.count("maximum-level", 100);
        try {
            return LevelCurve.of(shapeOf(block, shape), maximum);
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static CurveShape shapeOf(Section block, String shape) {
        return switch (shape) {
            case "linear" -> new CurveShape.Linear(block.number("base", 100), block.number("step", 50));
            case "geometric" -> new CurveShape.Geometric(block.number("base", 100), block.number("factor", 1.08));
            default -> throw block.fail("shape", "a curve is linear or geometric, and the file writes " + shape);
        };
    }

    private static NumericNodes numericNodes(Section block, String defaultPrefix, double fallback) {
        if (!block.exists()) {
            return new NumericNodes(defaultPrefix, fallback, NumericNodes.Pick.HIGHEST);
        }
        block.allowOnly(Keys.NUMERIC_NODE);
        String prefix = block.string("node", defaultPrefix);
        return new NumericNodes(
                prefix.endsWith(".") ? prefix : prefix + ".",
                block.number("default", fallback),
                NumericNodes.Pick.HIGHEST);
    }

    private static LeaveCost leaveCost(Section block) {
        if (!block.exists()) {
            return LeaveCost.free();
        }
        Optional<String> plain = block.selfString();
        if (plain.isPresent()) {
            return new LeaveCost(formulaOf(block, "", plain.get()), Map.of());
        }
        block.allowOnly(Keys.LEAVE_COST);
        Section nodes = block.child("nodes");
        Map<String, Formula> byNode = new LinkedHashMap<>();
        nodes.strings().forEach((node, source) -> byNode.put(node, formulaOf(nodes, node, source)));
        return new LeaveCost(formula(block, "default", "0"), byNode);
    }

    private static Map<Currency, Bounds> bounds(Section block) {
        if (!block.exists()) {
            return Map.of();
        }
        block.allowOnly(currencyWords());
        Map<Currency, Bounds> found = new EnumMap<>(Currency.class);
        for (String word : block.keys()) {
            Currency currency = Currency.byId(word).orElseThrow();
            Section bound = block.child(word);
            bound.allowOnly(Keys.BOUND);
            try {
                found.put(
                        currency,
                        new Bounds(
                                bound.number("floor", Double.NEGATIVE_INFINITY),
                                bound.number("ceiling", Double.POSITIVE_INFINITY)));
            } catch (IllegalArgumentException impossible) {
                throw bound.refusing(impossible);
            }
        }
        return found;
    }

    private static PriceTable prices(Section block) {
        if (!block.exists()) {
            return PriceTable.EMPTY;
        }
        block.allowOnly(actionWords());
        List<PricedAction> rows = new ArrayList<>();
        for (String word : block.keys()) {
            ActionType type = ActionType.byId(word).orElseThrow();
            Section targets = block.child(word);
            for (String target : targets.keys()) {
                rows.add(row(type, target, targets.child(target)));
            }
        }
        try {
            return PriceTable.of(rows);
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static PricedAction row(ActionType type, String target, Section block) {
        Optional<String> plain = block.selfString();
        Map<Currency, Formula> wages = new EnumMap<>(Currency.class);
        if (plain.isPresent()) {
            wages.put(Currency.MONEY, formulaOf(block, "", plain.get()));
            return build(block, type, target, wages, 1, 0, 0);
        }
        block.allowOnly(Keys.PRICE);
        for (Currency currency : Currency.values()) {
            if (block.has(currency.id())) {
                wages.put(currency, formula(block, currency.id(), "0"));
            }
        }
        if (wages.isEmpty()) {
            throw block.failHere("this row pays nothing, so nothing would ever fire it");
        }
        return build(
                block,
                type,
                target,
                wages,
                block.count("from-level", 1),
                block.count("until-level", 0),
                block.count("soft-limit", 0));
    }

    private static PricedAction build(
            Section block,
            ActionType type,
            String target,
            Map<Currency, Formula> wages,
            int fromLevel,
            int untilLevel,
            int softLimit) {
        try {
            return new PricedAction(type, target, wages, fromLevel, untilLevel, softLimit);
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static List<LevelReward> rewards(Section block) {
        if (!block.exists()) {
            return List.of();
        }
        List<LevelReward> found = new ArrayList<>();
        Map<Integer, String> seen = new HashMap<>();
        for (String word : block.keys()) {
            Section reward = block.child(word);
            reward.allowOnly(Keys.REWARD);
            int level = levelOf(block, word);
            if (seen.putIfAbsent(level, word) != null) {
                throw block.failHere("two rewards sit at level " + level);
            }
            try {
                found.add(new LevelReward(
                        level,
                        reward.requiredString("icon"),
                        reward.lines("requirements"),
                        reward.lines("actions"),
                        reward.flag("automatic", true)));
            } catch (IllegalArgumentException impossible) {
                throw reward.refusing(impossible);
            }
        }
        found.sort((left, right) -> Integer.compare(left.level(), right.level()));
        return List.copyOf(found);
    }

    private static int levelOf(Section block, String word) {
        try {
            return Integer.parseInt(word.trim());
        } catch (NumberFormatException notALevel) {
            throw block.fail(word, "a reward is written under the level it unlocks at", notALevel);
        }
    }

    private static Formula formula(Section block, String key, String fallback) {
        return formulaOf(block, key, block.string(key, fallback));
    }

    private static Formula formulaOf(Section block, String key, String source) {
        try {
            Formula formula = Formula.of(source);
            formula.validate();
            return formula;
        } catch (FormulaException malformed) {
            throw block.refusing(key, malformed);
        }
    }

    private static List<String> actionWords() {
        List<String> words = new ArrayList<>();
        for (ActionType type : ActionType.values()) {
            words.add(type.id());
        }
        return List.copyOf(words);
    }

    private static List<String> currencyWords() {
        List<String> words = new ArrayList<>();
        for (Currency currency : Currency.values()) {
            words.add(currency.id());
        }
        return List.copyOf(words);
    }
}
