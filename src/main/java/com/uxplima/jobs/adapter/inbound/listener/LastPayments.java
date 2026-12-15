package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.domain.Payslip;

public final class LastPayments {

    private final Map<UUID, Payslip> last = new ConcurrentHashMap<>();

    public void remember(UUID player, Payslip slip) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(slip, "slip");
        if (!slip.payments().isEmpty()) {
            last.put(player, slip);
        }
    }

    public Optional<Payslip> of(UUID player) {
        return Optional.ofNullable(last.get(player));
    }

    public void forget(UUID player) {
        last.remove(player);
    }
}
