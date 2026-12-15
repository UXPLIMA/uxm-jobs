package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.WorkCircumstance;
import com.uxplima.jobs.domain.WorkEvent;

public final class BlockWorkListener implements Listener {

    private final WorkReporter reporter;
    private final java.util.function.Supplier<PluginSettings.Snapshot> settings;

    private final ContentTargets targets;

    public BlockWorkListener(
            WorkReporter reporter,
            java.util.function.Supplier<PluginSettings.Snapshot> settings,
            ContentTargets targets) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.targets = Objects.requireNonNull(targets, "targets");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        String material = targets.nameOf(block);
        if (!fullyGrown(block)) {
            return;
        }
        reporter.report(player, work(player, ActionType.MINE, material, block));
        for (ItemStack drop : block.getDrops(player.getInventory().getItemInMainHand(), player)) {
            reporter.report(player, work(player, ActionType.BLOCK_DROP, targets.nameOf(drop), block));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        reporter.report(player, work(player, ActionType.PLACE, targets.nameOf(block), block));
    }

    private WorkEvent work(Player player, ActionType type, String target, Block block) {
        WorkCircumstance base = WorkReporter.circumstance(player);
        boolean generator = settings.get().rules().protections().isGeneratorMaterial(idOf(block.getType()));
        WorkCircumstance circumstance = new WorkCircumstance(
                base.world(),
                base.creative(),
                false,
                false,
                false,
                false,
                false,
                false,
                1.0,
                base.vehicle(),
                generator);
        return WorkEvent.at(
                player.getUniqueId(), type, target, WorkReporter.blockAt(block.getLocation()), circumstance);
    }

    private static boolean fullyGrown(Block block) {
        if (!(block.getBlockData() instanceof Ageable crop)) {
            return true;
        }
        return crop.getAge() >= crop.getMaximumAge();
    }

    private static final Set<Material> NO_DROP_ROW = Set.of(Material.AIR);

    private static String idOf(Material material) {
        return NO_DROP_ROW.contains(material) ? "" : material.name().toLowerCase(Locale.ROOT);
    }
}
