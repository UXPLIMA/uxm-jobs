package com.uxplima.jobs.adapter.outbound.economy;

import java.util.Optional;

public interface CurrencyCheck {

    Optional<String> problemInRequirement(String line);

    Optional<String> problemInAction(String line);

    Optional<String> problemInCurrency(String written);

    static CurrencyCheck none() {
        return new CurrencyCheck() {

            @Override
            public Optional<String> problemInRequirement(String line) {
                return Optional.empty();
            }

            @Override
            public Optional<String> problemInAction(String line) {
                return Optional.empty();
            }

            @Override
            public Optional<String> problemInCurrency(String written) {
                return Optional.empty();
            }
        };
    }
}
