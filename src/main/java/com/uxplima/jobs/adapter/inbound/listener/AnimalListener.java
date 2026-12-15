package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.domain.ActionType;

public final class AnimalListener implements Listener {

    private final WorkReporter reporter;

    private final ContentTargets targets;

    public AnimalListener(WorkReporter reporter, ContentTargets targets) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.targets = Objects.requireNonNull(targets, "targets");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (!(event.getBreeder() instanceof Player player)) {
            return;
        }
        reporter.report(player, ActionType.BREED, typeOf(event.getEntity()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (!(event.getOwner() instanceof Player player)) {
            return;
        }
        reporter.report(player, ActionType.TAME, typeOf(event.getEntity()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        for (ItemStack drop : event.getDrops()) {
            reporter.report(event.getPlayer(), ActionType.SHEAR, targets.nameOf(drop));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        ItemStack result = event.getItemStack();
        if (result == null) {
            return;
        }
        String bucket = targets.nameOf(result);
        ActionType type = bucket.equals("milk_bucket") ? ActionType.MILK : ActionType.BUCKET_FILL;
        String target = type == ActionType.MILK ? "cow" : bucket;
        reporter.report(event.getPlayer(), type, target);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBucketEntity(PlayerBucketEntityEvent event) {
        reporter.report(event.getPlayer(), ActionType.BUCKET_FILL, targets.nameOf(event.getEntityBucket()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMilk(org.bukkit.event.player.PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItem(event.getHand());
        if (held == null || held.getType() != Material.BUCKET) {
            return;
        }
        reporter.report(player, ActionType.MILK, typeOf(event.getRightClicked()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH
                && event.getState() != PlayerFishEvent.State.CAUGHT_ENTITY) {
            return;
        }
        org.bukkit.entity.Entity caught = event.getCaught();
        if (caught == null) {
            return;
        }
        if (caught instanceof org.bukkit.entity.Item item) {
            reporter.report(event.getPlayer(), ActionType.FISH_ITEM, targets.nameOf(item.getItemStack()));
            return;
        }
        reporter.report(event.getPlayer(), ActionType.FISH_MOB, typeOf(caught));
    }

    private String typeOf(org.bukkit.entity.Entity entity) {
        return targets.nameOf(entity);
    }
}
