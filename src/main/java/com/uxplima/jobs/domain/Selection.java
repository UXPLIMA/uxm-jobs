package com.uxplima.jobs.domain;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record Selection(@Nullable BlockRef first, @Nullable BlockRef second) {

    public static final Selection EMPTY = new Selection(null, null);

    public Selection withFirst(BlockRef corner) {
        Objects.requireNonNull(corner, "corner");
        return new Selection(corner, sameWorld(corner, second) ? second : null);
    }

    public Selection withSecond(BlockRef corner) {
        Objects.requireNonNull(corner, "corner");
        return new Selection(sameWorld(corner, first) ? first : null, corner);
    }

    public boolean isComplete() {
        return first != null && second != null;
    }

    public Optional<Cuboid> box() {
        BlockRef one = first;
        BlockRef other = second;
        if (one == null || other == null) {
            return Optional.empty();
        }
        return Optional.of(Cuboid.between(one.world(), one.x(), one.y(), one.z(), other.x(), other.y(), other.z()));
    }

    public Optional<Cuboid> frame() {
        Optional<Cuboid> whole = box();
        if (whole.isPresent()) {
            return whole;
        }
        BlockRef only = first == null ? second : first;
        return only == null
                ? Optional.empty()
                : Optional.of(Cuboid.between(only.world(), only.x(), only.y(), only.z(), only.x(), only.y(), only.z()));
    }

    private static boolean sameWorld(BlockRef corner, @Nullable BlockRef other) {
        return other != null && other.world().equals(corner.world());
    }
}
