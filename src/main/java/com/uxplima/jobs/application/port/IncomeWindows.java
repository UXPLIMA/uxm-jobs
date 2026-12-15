package com.uxplima.jobs.application.port;

import java.util.UUID;

import com.uxplima.jobs.domain.Currency;

public interface IncomeWindows {

    double earned(UUID player, Currency currency);

    void add(UUID player, Currency currency, double gross);

    long resetsAt(UUID player);

    void rollWindows(long nowMillis);
}
