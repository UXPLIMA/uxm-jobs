package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.jobs.domain.Cuboid;
import com.uxplima.jobs.domain.Selection;

public final class WandSelections {

    private final Map<UUID, Selection> marked = new ConcurrentHashMap<>();

    public Selection markFirst(UUID player, com.uxplima.jobs.domain.BlockRef corner) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(corner, "corner");
        return marked.compute(player, (id, held) -> (held == null ? Selection.EMPTY : held).withFirst(corner));
    }

    public Selection markSecond(UUID player, com.uxplima.jobs.domain.BlockRef corner) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(corner, "corner");
        return marked.compute(player, (id, held) -> (held == null ? Selection.EMPTY : held).withSecond(corner));
    }

    public Selection of(UUID player) {
        Objects.requireNonNull(player, "player");
        return marked.getOrDefault(player, Selection.EMPTY);
    }

    public Optional<Cuboid> frameOf(UUID player) {
        return of(player).frame();
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        marked.remove(player);
    }

    public int size() {
        return marked.size();
    }
}
