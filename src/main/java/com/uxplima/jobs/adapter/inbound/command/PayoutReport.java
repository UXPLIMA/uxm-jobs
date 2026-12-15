package com.uxplima.jobs.adapter.inbound.command;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.PayoutLog;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class PayoutReport {

    public record Line(String job, String currency, double total, int payments, double share) {}

    private final PayoutLog payouts;
    private final Clock clock;
    private final Supplier<Long> windowMillis;

    private volatile List<Line> lines = List.of();
    private volatile long refreshedAtMillis;

    public PayoutReport(PayoutLog payouts, Clock clock, Supplier<Long> windowMillis) {
        this.payouts = Objects.requireNonNull(payouts, "payouts");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.windowMillis = Objects.requireNonNull(windowMillis, "windowMillis");
    }

    public List<Line> lines() {
        return lines;
    }

    public long refreshedAtMillis() {
        return refreshedAtMillis;
    }

    public double totalOf(String currency) {
        Objects.requireNonNull(currency, "currency");
        double total = 0;
        for (Line line : lines) {
            if (line.currency().equals(currency)) {
                total += line.total();
            }
        }
        return total;
    }

    public void refresh() {
        List<PayoutLog.Row> rows = payouts.since(clock.millis() - windowMillis.get());
        Map<String, Line> gathered = new LinkedHashMap<>();
        double money = 0;
        for (PayoutLog.Row row : rows) {
            String key = row.job() + " " + row.currency();
            Line before = gathered.get(key);
            gathered.put(
                    key,
                    new Line(
                            row.job(),
                            row.currency(),
                            (before == null ? 0 : before.total()) + row.total(),
                            (before == null ? 0 : before.payments()) + row.payments(),
                            0));
            money += row.total();
        }
        this.lines = shared(gathered.values(), money);
        this.refreshedAtMillis = clock.millis();
    }

    public com.uxplima.uxmlib.scheduler.TaskHandle refreshEvery(Scheduler scheduler, Duration period) {
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(period, "period");
        return scheduler.asyncTimer(period, period, handle -> refresh());
    }

    private static List<Line> shared(Iterable<Line> gathered, double whole) {
        List<Line> found = new ArrayList<>();
        for (Line line : gathered) {
            found.add(new Line(
                    line.job(), line.currency(), line.total(), line.payments(), whole == 0 ? 0 : line.total() / whole));
        }
        found.sort(Comparator.comparingDouble(Line::total).reversed());
        return List.copyOf(found);
    }
}
