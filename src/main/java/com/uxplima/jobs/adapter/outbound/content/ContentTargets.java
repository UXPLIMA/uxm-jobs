package com.uxplima.jobs.adapter.outbound.content;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmlib.content.CustomHarvests;
import com.uxplima.uxmlib.content.CustomItems;
import com.uxplima.uxmlib.content.CustomMobs;
import com.uxplima.uxmlib.content.PetOwners;

public final class ContentTargets {

    private final CustomItems items;

    private final CustomMobs mobs;

    private final CustomHarvests harvests;

    private final PetOwners pets;

    public ContentTargets(CustomItems items, CustomMobs mobs, CustomHarvests harvests, PetOwners pets) {
        this.items = Objects.requireNonNull(items, "items");
        this.mobs = Objects.requireNonNull(mobs, "mobs");
        this.harvests = Objects.requireNonNull(harvests, "harvests");
        this.pets = Objects.requireNonNull(pets, "pets");
    }

    public static ContentTargets none() {
        return new ContentTargets(CustomItems.NONE, CustomMobs.NONE, CustomHarvests.NONE, PetOwners.NONE);
    }

    public String nameOf(Block block) {
        Objects.requireNonNull(block, "block");
        return harvests.cropAt(block).or(() -> items.idOfBlock(block)).orElseGet(() -> plain(block.getType()));
    }

    public String nameOf(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        return harvests.catchOf(stack).or(() -> items.idOf(stack)).orElseGet(() -> plain(stack.getType()));
    }

    public String nameOf(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        return mobs.idOf(entity).orElseGet(() -> entity.getType().name().toLowerCase(Locale.ROOT));
    }

    public int countOf(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        return Math.max(1, mobs.countOf(entity));
    }

    public Optional<UUID> petOwner(Entity entity) {
        Objects.requireNonNull(entity, "entity");
        return pets.ownerOf(entity);
    }

    public boolean active() {
        return items.active() || mobs.active() || harvests.active() || pets.active();
    }

    private static String plain(Material material) {
        return material.name().toLowerCase(Locale.ROOT);
    }
}
