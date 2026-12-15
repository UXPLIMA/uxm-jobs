package com.uxplima.jobs.adapter.outbound.economy;

import java.util.List;
import java.util.Objects;

public record EconomyOptions(
        List<String> currencies,
        long treasuryWaitMillis,
        List<PlaceholderCurrency> placeholderCurrencies,
        List<Bridge> bridges) {

    public EconomyOptions {
        Objects.requireNonNull(currencies, "currencies");
        if (treasuryWaitMillis < 1) {
            throw new IllegalArgumentException("a Treasury call waits longer than nothing, got: " + treasuryWaitMillis);
        }
        currencies = List.copyOf(currencies);
        placeholderCurrencies = List.copyOf(placeholderCurrencies);
        bridges = List.copyOf(bridges);
    }

    public static EconomyOptions of(String currency, long treasuryWaitMillis) {
        Objects.requireNonNull(currency, "currency");
        return of(currency.isBlank() ? List.of() : List.of(currency), treasuryWaitMillis);
    }

    public static EconomyOptions of(List<String> currencies, long treasuryWaitMillis) {
        return new EconomyOptions(currencies, treasuryWaitMillis, List.of(), List.of());
    }

    public record PlaceholderCurrency(String id, String balance, String take, String thousands) {

        public PlaceholderCurrency {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(balance, "balance");
            Objects.requireNonNull(take, "take");
            Objects.requireNonNull(thousands, "thousands");
        }
    }

    public record Bridge(
            String id,
            String plugin,
            String providerClass,
            String access,
            String accessor,
            String balanceMethod,
            String takeMethod,
            String argument,
            String answer,
            String currencies,
            String currencyClass,
            String currencyLookup,
            boolean takeNegates,
            String caller) {

        public Bridge {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(providerClass, "providerClass");
            Objects.requireNonNull(access, "access");
            Objects.requireNonNull(accessor, "accessor");
            Objects.requireNonNull(balanceMethod, "balanceMethod");
            Objects.requireNonNull(takeMethod, "takeMethod");
            Objects.requireNonNull(argument, "argument");
            Objects.requireNonNull(answer, "answer");
            Objects.requireNonNull(currencies, "currencies");
            Objects.requireNonNull(currencyClass, "currencyClass");
            Objects.requireNonNull(currencyLookup, "currencyLookup");
            Objects.requireNonNull(caller, "caller");
        }
    }
}
