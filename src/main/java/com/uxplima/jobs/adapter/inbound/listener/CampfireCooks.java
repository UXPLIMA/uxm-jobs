package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.domain.BlockRef;

public final class CampfireCooks {

    private static final long WINDOW_MILLIS = 300_000L;

    private static final int CAP = 4096;

    private record Slot(BlockRef block, String material) {}

    private record Cook(UUID player, long atMillis) {}

    private final Map<Slot, Cook> loaded = new ConcurrentHashMap<>();

    public void loaded(BlockRef block, String material, UUID player, long nowMillis) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(player, "player");
        if (loaded.size() >= CAP) {
            loaded.clear();
        }
        loaded.put(new Slot(block, material.toLowerCase(java.util.Locale.ROOT)), new Cook(player, nowMillis));
    }

    public Optional<UUID> take(BlockRef block, String material, long nowMillis) {
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(material, "material");
        Cook cook = loaded.remove(new Slot(block, material.toLowerCase(java.util.Locale.ROOT)));
        if (cook == null || nowMillis - cook.atMillis() > WINDOW_MILLIS) {
            return Optional.empty();
        }
        return Optional.of(cook.player());
    }

    public int prune(long nowMillis) {
        int before = loaded.size();
        loaded.values().removeIf(cook -> nowMillis - cook.atMillis() > WINDOW_MILLIS);
        return before - loaded.size();
    }

    public int size() {
        return loaded.size();
    }
}
