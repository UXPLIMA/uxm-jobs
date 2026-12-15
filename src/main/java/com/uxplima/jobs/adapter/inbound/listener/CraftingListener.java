package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.WorkCircumstance;
import com.uxplima.jobs.domain.WorkEvent;

public final class CraftingListener implements Listener {

    private final WorkReporter reporter;
    private final CampfireCooks campfires;
    private final Server server;
    private final Clock clock;

    private final ContentTargets targets;

    public CraftingListener(
            WorkReporter reporter, CampfireCooks campfires, Server server, Clock clock, ContentTargets targets) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.targets = Objects.requireNonNull(targets, "targets");
        this.campfires = Objects.requireNonNull(campfires, "campfires");
        this.server = Objects.requireNonNull(server, "server");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        reporter.report(player, ActionType.CRAFT, idOf(event.getRecipe().getResult()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSmelt(FurnaceExtractEvent event) {
        Player player = event.getPlayer();
        Block furnace = event.getBlock();
        boolean hopperFed = isHopperFed(furnace);
        WorkCircumstance base = WorkReporter.circumstance(player);
        WorkCircumstance circumstance = new WorkCircumstance(
                base.world(),
                base.creative(),
                false,
                false,
                hopperFed,
                !hopperFed,
                false,
                false,
                1.0,
                base.vehicle(),
                false);
        reporter.report(
                player,
                new WorkEvent(
                        player.getUniqueId(),
                        ActionType.SMELT,
                        event.getItemType().name().toLowerCase(Locale.ROOT),
                        null,
                        1,
                        circumstance));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLoadCampfire(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        ItemStack held = event.getItem();
        if (block == null
                || held == null
                || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || !isCampfire(block.getType())) {
            return;
        }
        campfires.loaded(
                WorkReporter.blockAt(block.getLocation()),
                held.getType().name(),
                event.getPlayer().getUniqueId(),
                clock.millis());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCampfire(BlockCookEvent event) {
        Block block = event.getBlock();
        if (!isCampfire(block.getType())) {
            return;
        }
        Optional<UUID> owner = campfires.take(
                WorkReporter.blockAt(block.getLocation()),
                event.getSource().getType().name(),
                clock.millis());
        if (owner.isEmpty()) {
            return;
        }
        Player cook = server.getPlayer(owner.get());
        if (cook == null) {
            return;
        }
        reporter.report(cook, ActionType.CAMPFIRE, idOf(event.getResult()), block.getLocation());
    }

    private static boolean isCampfire(org.bukkit.Material material) {
        return material == org.bukkit.Material.CAMPFIRE || material == org.bukkit.Material.SOUL_CAMPFIRE;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrew(BrewEvent event) {
        for (org.bukkit.entity.HumanEntity viewer : event.getContents().getViewers()) {
            if (viewer instanceof Player player) {
                reporter.report(player, ActionType.BREW, "potion");
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        for (org.bukkit.enchantments.Enchantment enchantment :
                event.getEnchantsToAdd().keySet()) {
            reporter.report(
                    event.getEnchanter(),
                    ActionType.ENCHANT,
                    enchantment.getKey().getKey());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onWorkbenchResult(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || event.getSlotType() != InventoryType.SlotType.RESULT) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir()) {
            return;
        }
        switch (event.getInventory().getType()) {
            case ANVIL -> reportRepair(player, event, result);
            case SMITHING, SMITHING_NEW -> reporter.report(player, ActionType.SMITH, idOf(result));
            case GRINDSTONE -> reporter.report(player, ActionType.GRIND, idOf(result));
            case MERCHANT -> reporter.report(player, ActionType.TRADE, idOf(result));
            default -> {}
        }
    }

    private void reportRepair(Player player, InventoryClickEvent event, ItemStack result) {
        if (!(event.getInventory() instanceof AnvilInventory anvil)) {
            return;
        }
        ItemStack first = anvil.getFirstItem();
        if (first == null || !restoredDurability(first, result)) {
            return;
        }
        reporter.report(player, ActionType.REPAIR, idOf(result));
    }

    private static boolean restoredDurability(ItemStack before, ItemStack after) {
        if (!(before.getItemMeta() instanceof Damageable was) || !(after.getItemMeta() instanceof Damageable now)) {
            return false;
        }
        return now.getDamage() < was.getDamage();
    }

    private static boolean isHopperFed(Block furnace) {
        for (org.bukkit.block.BlockFace face : org.bukkit.block.BlockFace.values()) {
            Block neighbour = furnace.getRelative(face);
            if (neighbour.getType() == org.bukkit.Material.HOPPER) {
                return true;
            }
        }
        return false;
    }

    private String idOf(ItemStack item) {
        return targets.nameOf(item);
    }
}
