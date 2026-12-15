package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;

final class ChargeableFile {

    private final Path file;
    private final CurrencyCheck currencies;
    private final List<String> problems = new ArrayList<>();

    ChargeableFile(Path file, CurrencyCheck currencies) {
        this.file = Objects.requireNonNull(file, "file");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
    }

    ChargeableFile currency(String key, String written) {
        currencies.problemInCurrency(written).ifPresent(problem -> problems.add(key + " " + problem));
        return this;
    }

    ChargeableFile requirements(String key, List<String> lines) {
        for (String line : lines) {
            currencies.problemInRequirement(line).ifPresent(problem -> problems.add(key + " " + problem));
        }
        return this;
    }

    ChargeableFile actions(String key, List<String> lines) {
        for (String line : lines) {
            currencies.problemInAction(line).ifPresent(problem -> problems.add(key + " " + problem));
        }
        return this;
    }

    void orFail() {
        if (problems.isEmpty()) {
            return;
        }
        StringBuilder said = new StringBuilder("this file cannot be charged on this server:");
        for (String problem : problems) {
            said.append(System.lineSeparator()).append("  ").append(problem);
        }
        throw new ConfigException(file, "", said.toString());
    }
}
