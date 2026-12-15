package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.jobs.domain.ActionType;

public final class ToolWorkListener implements Listener {

    private static final java.util.Set<Material> AXES = java.util.Set.of(
            Material.WOODEN_AXE,
            Material.STONE_AXE,
            Material.IRON_AXE,
            Material.GOLDEN_AXE,
            Material.DIAMOND_AXE,
            Material.NETHERITE_AXE);

    private static final Map<Material, Material> SCRAPES = Map.ofEntries(
            Map.entry(Material.WAXED_COPPER_BLOCK, Material.COPPER_BLOCK),
            Map.entry(Material.WAXED_EXPOSED_COPPER, Material.EXPOSED_COPPER),
            Map.entry(Material.WAXED_WEATHERED_COPPER, Material.WEATHERED_COPPER),
            Map.entry(Material.WAXED_OXIDIZED_COPPER, Material.OXIDIZED_COPPER),
            Map.entry(Material.OXIDIZED_COPPER, Material.WEATHERED_COPPER),
            Map.entry(Material.WEATHERED_COPPER, Material.EXPOSED_COPPER),
            Map.entry(Material.EXPOSED_COPPER, Material.COPPER_BLOCK));

    private final WorkReporter reporter;

    public ToolWorkListener(WorkReporter reporter) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Block block = event.getClickedBlock();
        ItemStack held = event.getItem();
        if (block == null || held == null) {
            return;
        }
        Player player = event.getPlayer();
        Material material = block.getType();
        if (held.getType() == Material.HONEYCOMB && SCRAPES.containsValue(material)) {
            reporter.report(player, ActionType.WAX, idOf(material), block.getLocation());
            return;
        }
        if (!AXES.contains(held.getType())) {
            return;
        }
        if (SCRAPES.containsKey(material)) {
            reporter.report(player, ActionType.SCRAPE, idOf(material), block.getLocation());
            return;
        }
        if (isStrippable(material)) {
            reporter.report(player, ActionType.STRIP, idOf(material), block.getLocation());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBrush(BlockDropItemEvent event) {
        Material material = event.getBlockState().getType();
        if (material != Material.SUSPICIOUS_SAND && material != Material.SUSPICIOUS_GRAVEL) {
            return;
        }
        for (org.bukkit.entity.Item drop : event.getItems()) {
            reporter.report(
                    event.getPlayer(),
                    ActionType.BRUSH,
                    idOf(drop.getItemStack().getType()),
                    event.getBlock().getLocation());
        }
    }

    private static boolean isStrippable(Material material) {
        String name = material.name();
        return !name.startsWith("STRIPPED_")
                && (name.endsWith("_LOG")
                        || name.endsWith("_STEM")
                        || name.endsWith("_WOOD")
                        || name.endsWith("_HYPHAE"));
    }

    private static String idOf(Material material) {
        return material.name().toLowerCase(Locale.ROOT);
    }
}
