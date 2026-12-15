package com.uxplima.jobs.application.port;

import java.util.List;
import java.util.UUID;

import com.uxplima.jobs.domain.Payment;

public interface PayoutLog {

    void record(UUID player, Payment payment, long atMillis);

    List<Row> since(long millis);

    int pruneBefore(long millis);

    record Row(UUID player, String job, String actionKey, String currency, double total, int payments) {}
}
