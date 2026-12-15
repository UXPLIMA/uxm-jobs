package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ExploredChunks;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.WorkCircumstance;
import com.uxplima.jobs.domain.WorkEvent;
import com.uxplima.uxmlib.scheduler.Scheduler;

public final class ExploreListener implements Listener {

    private final WorkReporter reporter;
    private final JobCatalogue catalogue;
    private final ExploredChunks explored;
    private final Scheduler scheduler;
    private final Clock clock;

    private record Where(String world, int chunkX, int chunkZ) {}

    private final ConcurrentHashMap<UUID, Where> lastChunk = new ConcurrentHashMap<>();

    public ExploreListener(
            WorkReporter reporter, JobCatalogue catalogue, ExploredChunks explored, Scheduler scheduler, Clock clock) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.explored = Objects.requireNonNull(explored, "explored");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if ((event.getFrom().getBlockX() >> 4) == (event.getTo().getBlockX() >> 4)
                && (event.getFrom().getBlockZ() >> 4) == (event.getTo().getBlockZ() >> 4)) {
            return;
        }
        entered(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        entered(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        entered(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        lastChunk.remove(event.getPlayer().getUniqueId());
    }

    private void entered(Player player) {
        if (!anyJobPricesExploring()) {
            return;
        }
        Chunk chunk = player.getChunk();
        Where here = new Where(player.getWorld().getName(), chunk.getX(), chunk.getZ());
        if (here.equals(lastChunk.put(player.getUniqueId(), here))) {
            return;
        }
        if (player.isGliding() || player.isFlying()) {
            return;
        }
        UUID id = player.getUniqueId();
        String world = here.world();
        int chunkX = here.chunkX();
        int chunkZ = here.chunkZ();
        WorkCircumstance circumstance = WorkReporter.circumstance(player);
        scheduler.async(() -> {
            OptionalInt index = explored.visit(id, world, chunkX, chunkZ, clock.millis());
            if (index.isPresent()) {
                reporter.report(
                        player, WorkEvent.of(id, ActionType.EXPLORE, String.valueOf(index.getAsInt()), circumstance));
            }
        });
    }

    private boolean anyJobPricesExploring() {
        for (Job job : catalogue.all()) {
            if (job.prices().prices(ActionType.EXPLORE)) {
                return true;
            }
        }
        return false;
    }
}
