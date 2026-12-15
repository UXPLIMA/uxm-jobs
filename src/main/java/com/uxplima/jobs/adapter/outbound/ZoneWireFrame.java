package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Color;
import org.bukkit.Particle;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.jobs.domain.Cuboid;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;

public final class ZoneWireFrame {

    private final Scheduler scheduler;
    private final Server server;
    private final Function<UUID, Optional<Cuboid>> boxOf;
    private final Supplier<PluginSettings.Frame> settings;
    private final Map<UUID, TaskHandle> drawing = new ConcurrentHashMap<>();

    public ZoneWireFrame(
            Scheduler scheduler,
            Server server,
            Function<UUID, Optional<Cuboid>> boxOf,
            Supplier<PluginSettings.Frame> settings) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.server = Objects.requireNonNull(server, "server");
        this.boxOf = Objects.requireNonNull(boxOf, "boxOf");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public void follow(Player viewer) {
        Objects.requireNonNull(viewer, "viewer");
        if (!settings.get().enabled()) {
            return;
        }
        UUID id = viewer.getUniqueId();
        Duration period = Duration.ofMillis(settings.get().periodMillis());
        drawing.computeIfAbsent(id, key -> {
            AtomicReference<@Nullable TaskHandle> self = new AtomicReference<>();
            TaskHandle handle =
                    scheduler.entityTimer(viewer, Duration.ZERO, period, task -> drawTo(key, task, self.get()));
            self.set(handle);
            return handle;
        });
    }

    public void forget(UUID viewer) {
        Objects.requireNonNull(viewer, "viewer");
        TaskHandle running = drawing.remove(viewer);
        if (running != null) {
            running.cancel();
        }
    }

    public void stopAll() {
        drawing.values().forEach(TaskHandle::cancel);
        drawing.clear();
    }

    private void drawTo(UUID id, TaskHandle handle, @Nullable TaskHandle stored) {
        Player viewer = server.getPlayer(id);
        Optional<Cuboid> box = boxOf.apply(id);
        if (viewer == null
                || !viewer.isOnline()
                || box.isEmpty()
                || !settings.get().enabled()) {
            if (stored != null) {
                drawing.remove(id, stored);
            }
            handle.cancel();
            return;
        }
        Cuboid frame = box.get();
        if (!viewer.getWorld().getName().equals(frame.world())) {
            return;
        }
        PluginSettings.Frame how = settings.get();
        Particle.DustOptions dust = new Particle.DustOptions(colourOf(how.colour()), how.particleSize());
        List<Cuboid.Point> points = frame.outline(how.step(), how.maximumPoints());
        for (Cuboid.Point point : points) {
            viewer.spawnParticle(Particle.DUST, point.x(), point.y(), point.z(), 1, 0, 0, 0, 0, dust);
        }
    }

    private static Color colourOf(String hex) {
        String cleaned = hex.startsWith("#") ? hex.substring(1) : hex;
        try {
            return Color.fromRGB(Integer.parseInt(cleaned, 16));
        } catch (IllegalArgumentException notAColour) {
            return Color.fromRGB(0x4e, 0xcc, 0xa3);
        }
    }
}
