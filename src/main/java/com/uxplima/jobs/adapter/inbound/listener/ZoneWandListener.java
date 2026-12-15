package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.jobs.adapter.outbound.ZoneWireFrame;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Selection;
import com.uxplima.uxmlib.item.ItemBuilder;
import com.uxplima.uxmlib.item.Pdc;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

public final class ZoneWandListener implements Listener {

    public static final String PERMISSION = "uxmjobs.admin.zone";

    private final Messages messages;
    private final WandSelections selections;
    private final ZoneWireFrame frame;
    private final NamespacedKey tag;

    public ZoneWandListener(
            org.bukkit.plugin.Plugin plugin, Messages messages, WandSelections selections, ZoneWireFrame frame) {
        Objects.requireNonNull(plugin, "plugin");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.selections = Objects.requireNonNull(selections, "selections");
        this.frame = Objects.requireNonNull(frame, "frame");
        this.tag = new NamespacedKey(plugin, "zone-wand");
    }

    public ItemStack wand(Player holder, String material) {
        Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(material, "material");
        return ItemBuilder.of(materialOf(material))
                .name(messages.render(holder, Keys.ZONE_WAND_NAME))
                .lore(messages.render(holder, Keys.ZONE_WAND_LORE))
                .editPersistentData(data -> Pdc.set(data, tag, PersistentDataType.BYTE, (byte) 1))
                .build();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        Block block = event.getClickedBlock();
        if (block == null || !isWand(event.getItem()) || !player.hasPermission(PERMISSION)) {
            return;
        }
        boolean first = event.getAction() == Action.LEFT_CLICK_BLOCK;
        if (!first && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        event.setCancelled(true);
        BlockRef corner = new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        Selection marked = first
                ? selections.markFirst(player.getUniqueId(), corner)
                : selections.markSecond(player.getUniqueId(), corner);
        frame.follow(player);
        say(player, first, corner, marked);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        selections.forget(event.getPlayer().getUniqueId());
        frame.forget(event.getPlayer().getUniqueId());
    }

    private void say(Player player, boolean first, BlockRef corner, Selection marked) {
        messages.send(
                player,
                first ? Keys.ZONE_CORNER_FIRST : Keys.ZONE_CORNER_SECOND,
                Text.placeholder("x", String.valueOf(corner.x())),
                Text.placeholder("y", String.valueOf(corner.y())),
                Text.placeholder("z", String.valueOf(corner.z())));
        marked.box()
                .ifPresent(box -> messages.send(
                        player, Keys.ZONE_SELECTION_SIZE, Text.placeholder("blocks", String.valueOf(box.volume()))));
    }

    private boolean isWand(@Nullable ItemStack item) {
        return item != null && !item.getType().isAir() && Pdc.read(item).has(tag, PersistentDataType.BYTE);
    }

    private static Material materialOf(String name) {
        Material found = Material.matchMaterial(name.trim().toLowerCase(Locale.ROOT));
        return found == null || found.isAir() ? Material.GOLDEN_HOE : found;
    }
}
