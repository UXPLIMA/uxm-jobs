package com.uxplima.jobs.adapter.outbound;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import com.uxplima.jobs.application.port.PlayerNodes;

public final class BukkitPlayerNodes implements PlayerNodes {

    private record Snapshot(List<String> nodes) {

        List<Double> numbersUnder(String prefix) {
            List<Double> found = new ArrayList<>();
            for (String node : nodes) {
                numberAfter(node, prefix).ifPresent(found::add);
            }
            return List.copyOf(found);
        }

        boolean has(String node) {
            return nodes.contains(node);
        }
    }

    private static final Snapshot NOTHING = new Snapshot(List.of());

    private final Server server;
    private final Map<UUID, Snapshot> snapshots = new ConcurrentHashMap<>();

    public BukkitPlayerNodes(Server server) {
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public List<Double> numbersUnder(UUID player, String prefix) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(prefix, "prefix");
        return snapshotOf(player).numbersUnder(prefix);
    }

    @Override
    public boolean has(UUID player, String node) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(node, "node");
        return snapshotOf(player).has(node);
    }

    @Override
    public List<String> heldOf(UUID player, Collection<String> nodes) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(nodes, "nodes");
        Snapshot snapshot = snapshotOf(player);
        return nodes.stream().filter(snapshot::has).toList();
    }

    public void refresh(Player player) {
        Objects.requireNonNull(player, "player");
        Set<String> held = new LinkedHashSet<>();
        for (PermissionAttachmentInfo permission : player.getEffectivePermissions()) {
            if (permission.getValue()) {
                held.add(permission.getPermission());
            }
        }
        snapshots.put(player.getUniqueId(), new Snapshot(List.copyOf(held)));
    }

    public void forget(UUID player) {
        snapshots.remove(player);
    }

    public void refreshEveryone(com.uxplima.uxmlib.scheduler.Scheduler scheduler) {
        Objects.requireNonNull(scheduler, "scheduler");
        for (Player online : server.getOnlinePlayers()) {
            scheduler.entity(online, () -> refresh(online));
        }
    }

    private Snapshot snapshotOf(UUID player) {
        Snapshot known = snapshots.get(player);
        return known == null ? NOTHING : known;
    }

    private static Optional<Double> numberAfter(String node, String prefix) {
        if (!node.regionMatches(true, 0, prefix, 0, prefix.length())) {
            return Optional.empty();
        }
        String tail = node.substring(prefix.length());
        if (tail.isEmpty() || tail.indexOf('.') >= 0) {
            return Optional.empty();
        }
        try {
            return Optional.of(Double.parseDouble(tail));
        } catch (NumberFormatException notANumber) {
            return Optional.empty();
        }
    }
}
