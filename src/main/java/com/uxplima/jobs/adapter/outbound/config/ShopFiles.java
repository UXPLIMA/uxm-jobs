package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.ShopEntry;
import com.uxplima.uxmlib.config.HoconConfig;

public final class ShopFiles {

    private static final String LINES = "lines";

    private ShopFiles() {}

    public static List<ShopEntry> load(Path file) {
        return load(file, CurrencyCheck.none());
    }

    public static List<ShopEntry> load(Path file, CurrencyCheck currencies) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(currencies, "currencies");
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        Section root = Section.root(file, HoconConfig.load(file).root());
        root.allowOnly(List.of(LINES));
        Section lines = root.child(LINES);
        List<ShopEntry> found = new ArrayList<>();
        Map<Integer, String> taken = new LinkedHashMap<>();
        for (String id : lines.keys()) {
            ShopEntry entry = read(id, lines.child(id));
            String already = taken.putIfAbsent(entry.order(), id);
            if (already != null) {
                throw lines.fail(id, "order " + entry.order() + " already holds " + already);
            }
            found.add(entry);
        }
        ChargeableFile check = new ChargeableFile(file, currencies);
        for (ShopEntry entry : found) {
            check.actions("lines." + entry.id() + ".actions", entry.actions());
        }
        check.orFail();
        found.sort((left, right) -> Integer.compare(left.order(), right.order()));
        return List.copyOf(found);
    }

    private static ShopEntry read(String id, Section block) {
        block.allowOnly(Keys.SHOP_ENTRY);
        try {
            return new ShopEntry(
                    id.toLowerCase(Locale.ROOT),
                    translations(block.child("name"), id),
                    translations(block.child("description"), ""),
                    block.string("icon", "paper"),
                    block.count("order", 0),
                    block.number("cost", 0),
                    jobOf(block),
                    block.count("job-level", 0),
                    block.count("total-level", 0),
                    block.string("permission", ""),
                    block.count("stock", 0),
                    block.lines("actions"));
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static Optional<JobId> jobOf(Section block) {
        String written = block.string("job", "");
        if (written.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(JobId.of(written));
        } catch (IllegalArgumentException notAJobName) {
            throw block.refusing("job", notAJobName);
        }
    }

    private static Map<String, String> translations(Section block, String fallback) {
        Optional<Map<String, String>> named = block.named(ShopEntry.DEFAULT_LANGUAGE);
        if (named.isPresent()) {
            return named.get();
        }
        Map<String, String> found = new LinkedHashMap<>();
        Optional<String> plain = block.selfString();
        if (plain.isPresent()) {
            found.put(ShopEntry.DEFAULT_LANGUAGE, plain.get());
            return Map.copyOf(found);
        }
        block.strings()
                .forEach((tag, value) -> found.put(tag.equals("default") ? ShopEntry.DEFAULT_LANGUAGE : tag, value));
        found.putIfAbsent(ShopEntry.DEFAULT_LANGUAGE, fallback);
        return Map.copyOf(found);
    }
}
