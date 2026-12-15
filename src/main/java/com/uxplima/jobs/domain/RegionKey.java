package com.uxplima.jobs.domain;

import java.util.Objects;

public record RegionKey(String world, int x, int z) {

    public RegionKey {
        Objects.requireNonNull(world, "world");
    }

    public static RegionKey of(BlockRef block, int chunksPerSide) {
        Objects.requireNonNull(block, "block");
        int side = Math.max(1, chunksPerSide);
        int chunkX = Math.floorDiv(block.x(), 16);
        int chunkZ = Math.floorDiv(block.z(), 16);
        return new RegionKey(block.world(), Math.floorDiv(chunkX, side), Math.floorDiv(chunkZ, side));
    }

    @Override
    public String toString() {
        return world + " " + x + " " + z;
    }
}
