package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.jobs.adapter.outbound.BukkitPlayerNodes;
import com.uxplima.jobs.adapter.outbound.LevelPermissions;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.adapter.outbound.ZoneEntry;
import com.uxplima.jobs.adapter.outbound.storage.SqlContracts;
import com.uxplima.jobs.adapter.outbound.storage.SqlDecayCounters;
import com.uxplima.jobs.adapter.outbound.storage.SqlIncomeWindows;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class JobSessionListener implements Listener {

    private final BukkitPlayerNodes nodes;
    private final SqlDecayCounters counters;
    private final SqlContracts contracts;
    private final SqlIncomeWindows windows;
    private final LevelPermissions permissions;
    private final PaymentFeedback feedback;
    private final LastPayments lastPayments;
    private final EmploymentRepository repository;
    private final Scheduler scheduler;
    private final ZoneEntry zoneEntry;

    public JobSessionListener(
            BukkitPlayerNodes nodes,
            SqlDecayCounters counters,
            SqlContracts contracts,
            SqlIncomeWindows windows,
            LevelPermissions permissions,
            PaymentFeedback feedback,
            LastPayments lastPayments,
            EmploymentRepository repository,
            Scheduler scheduler,
            ZoneEntry zoneEntry) {
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.counters = Objects.requireNonNull(counters, "counters");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.lastPayments = Objects.requireNonNull(lastPayments, "lastPayments");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.zoneEntry = Objects.requireNonNull(zoneEntry, "zoneEntry");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        nodes.refresh(player);
        zoneEntry.refresh(player);
        scheduler.async(() -> {
            counters.load(id);
            contracts.load(id);
            windows.load(id);
            scheduler.entity(player, () -> permissions.refresh(player, repository.of(id)));
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        nodes.forget(id);
        contracts.forget(id);
        permissions.clear(id);
        feedback.forget(id);
        lastPayments.forget(id);
        zoneEntry.forget(id);
    }
}
