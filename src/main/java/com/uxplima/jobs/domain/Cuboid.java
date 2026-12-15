package com.uxplima.jobs.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public record Cuboid(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    public Cuboid {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a box sits in a named world");
        }
    }

    public static Cuboid between(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new Cuboid(
                world,
                Math.min(x1, x2),
                Math.min(y1, y2),
                Math.min(z1, z2),
                Math.max(x1, x2),
                Math.max(y1, y2),
                Math.max(z1, z2));
    }

    public boolean holds(BlockRef block) {
        Objects.requireNonNull(block, "block");
        return block.world().equals(world)
                && block.x() >= minX
                && block.x() <= maxX
                && block.y() >= minY
                && block.y() <= maxY
                && block.z() >= minZ
                && block.z() <= maxZ;
    }

    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public record Point(double x, double y, double z) {}

    public List<Point> outline(double step, int limit) {
        if (!(step > 0)) {
            throw new IllegalArgumentException("a frame step is above zero, got: " + step);
        }
        if (limit < 8) {
            throw new IllegalArgumentException("a frame holds at least its eight corners, got: " + limit);
        }
        double spacing = spacingFor(step, limit);
        double lowX = minX;
        double lowY = minY;
        double lowZ = minZ;
        double highX = maxX + 1.0;
        double highY = maxY + 1.0;
        double highZ = maxZ + 1.0;
        List<Point> points = new ArrayList<>();
        for (double x : new double[] {lowX, highX}) {
            for (double z : new double[] {lowZ, highZ}) {
                walk(points, lowY, highY, spacing, along -> new Point(x, along, z));
            }
        }
        for (double x : new double[] {lowX, highX}) {
            for (double y : new double[] {lowY, highY}) {
                walk(points, lowZ, highZ, spacing, along -> new Point(x, y, along));
            }
        }
        for (double y : new double[] {lowY, highY}) {
            for (double z : new double[] {lowZ, highZ}) {
                walk(points, lowX, highX, spacing, along -> new Point(along, y, z));
            }
        }
        return List.copyOf(points);
    }

    private double spacingFor(double step, int limit) {
        double spacing = step;
        while (pointCount(spacing) > limit) {
            spacing *= 2;
        }
        return spacing;
    }

    private long pointCount(double spacing) {
        long alongX = (long) Math.floor((maxX + 1.0 - minX) / spacing) + 1;
        long alongY = (long) Math.floor((maxY + 1.0 - minY) / spacing) + 1;
        long alongZ = (long) Math.floor((maxZ + 1.0 - minZ) / spacing) + 1;
        return 4 * (alongX + alongY + alongZ);
    }

    private static void walk(List<Point> into, double from, double to, double spacing, PointAt at) {
        for (double along = from; along < to; along += spacing) {
            into.add(at.of(along));
        }
        into.add(at.of(to));
    }

    private interface PointAt {
        Point of(double along);
    }
}
