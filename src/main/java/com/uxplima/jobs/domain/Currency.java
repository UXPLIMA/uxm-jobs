package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Optional;

public enum Currency {
    MONEY("money"),
    EXPERIENCE("experience"),
    POINTS("points");

    private final String id;

    Currency(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static Optional<Currency> byId(String raw) {
        String wanted = raw.trim().toLowerCase(Locale.ROOT);
        for (Currency currency : values()) {
            if (currency.id.equals(wanted)) {
                return Optional.of(currency);
            }
        }
        return Optional.empty();
    }
}
