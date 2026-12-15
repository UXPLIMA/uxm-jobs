package com.uxplima.jobs.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;

import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Payment;
import com.uxplima.jobs.domain.Payslip;
import org.jspecify.annotations.Nullable;

public final class SharedJobFeed {

    public static final String MARK = "uxmjobs:action-feed:1:";

    @SuppressWarnings("unchecked")
    private static final Class<Function<Object[], Object>> SERVICE =
            (Class<Function<Object[], Object>>) (Class<?>) Function.class;

    private final Plugin owner;
    private final Map<String, Consumer<Object[]>> listeners = new ConcurrentHashMap<>();
    private @Nullable Function<Object[], Object> registration;

    public SharedJobFeed(Plugin owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
    }

    public void publish() {
        if (registration != null) {
            return;
        }
        Function<Object[], Object> bridge = new Bridge(owner.getName(), this);
        this.registration = bridge;
        Bukkit.getServicesManager().register(SERVICE, bridge, owner, ServicePriority.Normal);
    }

    public void withdraw() {
        Function<Object[], Object> offered = registration;
        listeners.clear();
        registration = null;
        if (offered != null) {
            Bukkit.getServicesManager().unregister(SERVICE, offered);
        }
    }

    public void announce(UUID player, Payslip slip) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(slip, "slip");
        if (listeners.isEmpty() || slip.payments().isEmpty()) {
            return;
        }
        List<String> broken = new ArrayList<>();
        for (Object[] work : rowsOf(player, slip)) {
            listeners.forEach((token, listener) -> {
                try {
                    listener.accept(work);
                } catch (RuntimeException listenerFailed) {
                    broken.add(token);
                }
            });
        }
        broken.forEach(listeners::remove);
    }

    public int listenerCount() {
        return listeners.size();
    }

    String subscribe(Consumer<Object[]> listener) {
        String token = UUID.randomUUID().toString();
        listeners.put(token, listener);
        return token;
    }

    boolean unsubscribe(String token) {
        return listeners.remove(token) != null;
    }

    private static List<Object[]> rowsOf(UUID player, Payslip slip) {
        Map<String, double[]> perJob = new java.util.LinkedHashMap<>();
        Map<String, String[]> what = new java.util.LinkedHashMap<>();
        for (Payment payment : slip.payments()) {
            if (!payment.isPaid()) {
                continue;
            }
            String key = payment.job().value() + " " + payment.actionKey();
            perJob.computeIfAbsent(key, ignored -> new double[3])[indexOf(payment.currency())] += payment.amount();
            what.putIfAbsent(key, splitKey(payment));
        }
        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<String, double[]> paid : perJob.entrySet()) {
            String[] words = what.getOrDefault(paid.getKey(), new String[] {"", "", ""});
            double[] amounts = paid.getValue();
            rows.add(new Object[] {player, words[0], words[1], words[2], amounts[0], amounts[1], amounts[2]});
        }
        return rows;
    }

    private static String[] splitKey(Payment payment) {
        String key = payment.actionKey();
        int colon = key.indexOf(':');
        return colon < 0
                ? new String[] {payment.job().value(), key, ""}
                : new String[] {
                    payment.job().value(),
                    key.substring(0, colon),
                    key.substring(colon + 1).toLowerCase(Locale.ROOT)
                };
    }

    private static int indexOf(Currency currency) {
        return switch (currency) {
            case MONEY -> 0;
            case EXPERIENCE -> 1;
            case POINTS -> 2;
        };
    }

    private record Bridge(String plugin, SharedJobFeed feed) implements Function<Object[], Object> {

        @Override
        @SuppressWarnings("unchecked")
        public @Nullable Object apply(Object[] payload) {
            String verb = String.valueOf(payload[0]);
            return switch (verb) {
                case "subscribe" -> feed.subscribe((Consumer<Object[]>) payload[1]);
                case "unsubscribe" -> feed.unsubscribe(String.valueOf(payload[1]));
                default -> throw new IllegalArgumentException("unknown action feed verb: " + verb);
            };
        }

        @Override
        public String toString() {
            return MARK + plugin;
        }
    }
}
