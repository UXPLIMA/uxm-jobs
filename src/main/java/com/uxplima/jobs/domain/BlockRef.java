package com.uxplima.jobs.domain;

import java.util.Objects;

public record BlockRef(String world, int x, int y, int z) {

    public BlockRef {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a block sits in a named world");
        }
    }

    @Override
    public String toString() {
        return world + " " + x + " " + y + " " + z;
    }
}
