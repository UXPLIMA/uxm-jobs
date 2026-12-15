package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ZoneBlocks;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.ZoneBlock;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class ZoneRegeneration {

    private final Server server;
    private final Scheduler scheduler;
    private final ZoneBlocks owed;
    private final ConfiguredZones zones;
    private final Clock clock;
    private final Supplier<PluginSettings.Zones> settings;

    public ZoneRegeneration(
            Server server,
            Scheduler scheduler,
            ZoneBlocks owed,
            ConfiguredZones zones,
            Clock clock,
            Supplier<PluginSettings.Zones> settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.owed = Objects.requireNonNull(owed, "owed");
        this.zones = Objects.requireNonNull(zones, "zones");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public TaskHandle every(Duration interval) {
        Objects.requireNonNull(interval, "interval");
        return scheduler.asyncTimer(interval, interval, handle -> runOnce());
    }

    public int runOnce() {
        PluginSettings.Zones current = settings.get();
        if (!current.enabled()) {
            return 0;
        }
        List<ZoneBlock> due = owed.due(clock.millis(), current.regenerationBatch());
        for (ZoneBlock block : due) {
            restore(block);
        }
        return due.size();
    }

    private void restore(ZoneBlock owedBlock) {
        BlockRef where = owedBlock.block();
        World world = server.getWorld(where.world());
        Material material = Material.matchMaterial(owedBlock.material());
        if (world == null || material == null) {
            scheduler.async(() -> owed.settled(where));
            return;
        }
        if (zones.byId(owedBlock.zone()).isEmpty()) {
            scheduler.async(() -> owed.settled(where));
            return;
        }
        Location location = new Location(world, where.x(), where.y(), where.z());
        scheduler.region(location, () -> {
            location.getBlock().setType(material, false);
            scheduler.async(() -> owed.settled(where));
        });
    }
}
