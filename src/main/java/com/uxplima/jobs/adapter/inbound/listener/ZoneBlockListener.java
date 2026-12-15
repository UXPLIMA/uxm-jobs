package com.uxplima.jobs.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

import com.uxplima.jobs.adapter.outbound.ConfiguredZones;
import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ZoneBlocks;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Renewal;
import com.uxplima.jobs.domain.Zone;
import com.uxplima.jobs.domain.ZoneBlock;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ZoneBlockListener implements Listener {

    private static final Duration ONE_TICK = Duration.ofMillis(50);

    private final ConfiguredZones zones;
    private final ZoneBlocks owed;
    private final Scheduler scheduler;
    private final Clock clock;

    private final ContentTargets targets;

    public ZoneBlockListener(
            ConfiguredZones zones, ZoneBlocks owed, Scheduler scheduler, Clock clock, ContentTargets targets) {
        this.zones = Objects.requireNonNull(zones, "zones");
        this.targets = Objects.requireNonNull(targets, "targets");
        this.owed = Objects.requireNonNull(owed, "owed");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        String material = targets.nameOf(block);
        BlockRef where = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        Optional<Zone> covering = zones.covering(where);
        if (covering.isEmpty()) {
            return;
        }
        Zone zone = covering.get();
        Renewal renewal = zone.renewal();
        if (!renewal.renews(material)) {
            return;
        }
        if (!renewal.drops()) {
            event.setDropItems(false);
            event.setExpToDrop(0);
        }
        owed.owe(new ZoneBlock(zone.id(), where, material, clock.millis() + renewal.resetMillis()));
        placeFallback(block, renewal);
    }

    private void placeFallback(Block block, Renewal renewal) {
        Material fallback = Material.matchMaterial(renewal.placeholderMaterial());
        if (fallback == null || fallback.isAir()) {
            return;
        }
        scheduler.regionLater(block.getLocation(), ONE_TICK, () -> block.setType(fallback, false));
    }
}
