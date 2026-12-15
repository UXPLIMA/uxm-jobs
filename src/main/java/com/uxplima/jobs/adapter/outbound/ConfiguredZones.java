package com.uxplima.jobs.adapter.outbound;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiPredicate;

import com.uxplima.jobs.adapter.outbound.config.ZoneFiles;
import com.uxplima.jobs.application.port.ZoneMultipliers;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Zone;

public final class ConfiguredZones implements ZoneMultipliers {

    private final Path folder;
    private final boolean enabled;

    private volatile BiPredicate<UUID, Zone> entry = (player, zone) -> true;

    private volatile List<Zone> zones;

    public ConfiguredZones(Path folder, boolean enabled) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.enabled = enabled;
        this.zones = read();
    }

    public void readEntryFrom(BiPredicate<UUID, Zone> allows) {
        this.entry = Objects.requireNonNull(allows, "allows");
    }

    @Override
    public double at(UUID player, BlockRef block, Currency currency) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(currency, "currency");
        return allowed(player, block).map(zone -> zone.multiplierOf(currency)).orElse(1.0);
    }

    @Override
    public Optional<String> nameAt(UUID player, BlockRef block) {
        Objects.requireNonNull(player, "player");
        return allowed(player, block).map(Zone::id);
    }

    private Optional<Zone> allowed(UUID player, BlockRef block) {
        return covering(block).filter(zone -> entry.test(player, zone));
    }

    public Optional<Zone> covering(BlockRef block) {
        if (!enabled) {
            return Optional.empty();
        }
        for (Zone zone : zones) {
            if (zone.box().holds(block)) {
                return Optional.of(zone);
            }
        }
        return Optional.empty();
    }

    public List<Zone> all() {
        return zones;
    }

    public Optional<Zone> byId(String id) {
        Objects.requireNonNull(id, "id");
        for (Zone zone : zones) {
            if (zone.id().equals(id)) {
                return Optional.of(zone);
            }
        }
        return Optional.empty();
    }

    public void save(Zone zone) {
        Objects.requireNonNull(zone, "zone");
        ZoneFiles.save(folder, zone);
        reload();
    }

    public boolean delete(String id) {
        Objects.requireNonNull(id, "id");
        boolean removed = ZoneFiles.delete(folder, id);
        if (removed) {
            reload();
        }
        return removed;
    }

    public void reload() {
        this.zones = read();
    }

    private List<Zone> read() {
        Map<String, Zone> found = ZoneFiles.loadAll(folder);
        return List.copyOf(found.values());
    }
}
