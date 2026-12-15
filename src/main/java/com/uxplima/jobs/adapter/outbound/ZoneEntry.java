package com.uxplima.jobs.adapter.outbound;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.domain.Zone;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ZoneEntry {

    private final Server server;
    private final Scheduler scheduler;
    private final ConfiguredZones zones;
    private final RewardActions conditions;
    private final Map<UUID, Set<String>> passing = new ConcurrentHashMap<>();

    public ZoneEntry(Server server, Scheduler scheduler, ConfiguredZones zones, RewardActions conditions) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.zones = Objects.requireNonNull(zones, "zones");
        this.conditions = Objects.requireNonNull(conditions, "conditions");
    }

    public boolean allows(UUID player, Zone zone) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(zone, "zone");
        if (zone.requirements().isEmpty()) {
            return true;
        }
        Set<String> passed = passing.get(player);
        return passed != null && passed.contains(zone.id());
    }

    public void refresh(Player player) {
        Objects.requireNonNull(player, "player");
        scheduler.entity(player, () -> {
            Set<String> passed = new LinkedHashSet<>();
            for (Zone zone : zones.all()) {
                if (!zone.requirements().isEmpty()
                        && conditions.allows(player.getUniqueId(), zone.requirements(), Map.of())) {
                    passed.add(zone.id());
                }
            }
            passing.put(player.getUniqueId(), Set.copyOf(passed));
        });
    }

    public void refreshEveryone() {
        for (Player player : server.getOnlinePlayers()) {
            refresh(player);
        }
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        passing.remove(player);
    }
}
