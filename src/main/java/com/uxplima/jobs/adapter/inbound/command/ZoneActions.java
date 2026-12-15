package com.uxplima.jobs.adapter.inbound.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.jobs.adapter.inbound.gui.JobDialogs;
import com.uxplima.jobs.adapter.inbound.listener.WandSelections;
import com.uxplima.jobs.adapter.inbound.listener.ZoneWandListener;
import com.uxplima.jobs.adapter.outbound.ConfiguredZones;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.ZoneRegeneration;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.ZoneBlocks;
import com.uxplima.jobs.domain.Cuboid;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Renewal;
import com.uxplima.jobs.domain.Zone;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.slf4j.Logger;

public final class ZoneActions {

    private final ConfiguredZones zones;
    private final ZoneBlocks owed;
    private final ZoneWandListener wand;
    private final WandSelections selections;
    private final ZoneRegeneration regeneration;
    private final Messages messages;
    private final Logger logger;
    private final Supplier<PluginSettings.Zones> settings;
    private final JobDialogs dialogs;

    public ZoneActions(
            ConfiguredZones zones,
            ZoneBlocks owed,
            ZoneWandListener wand,
            WandSelections selections,
            ZoneRegeneration regeneration,
            Messages messages,
            Logger logger,
            Supplier<PluginSettings.Zones> settings,
            JobDialogs dialogs) {
        this.zones = Objects.requireNonNull(zones, "zones");
        this.owed = Objects.requireNonNull(owed, "owed");
        this.wand = Objects.requireNonNull(wand, "wand");
        this.selections = Objects.requireNonNull(selections, "selections");
        this.regeneration = Objects.requireNonNull(regeneration, "regeneration");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.dialogs = Objects.requireNonNull(dialogs, "dialogs");
    }

    public void giveWand(Player operator) {
        Objects.requireNonNull(operator, "operator");
        if (refusedBecauseOff(operator)) {
            return;
        }
        if (!operator.getInventory()
                .addItem(wand.wand(operator, settings.get().wandMaterial()))
                .isEmpty()) {
            messages.send(operator, Keys.ZONE_WAND_NO_ROOM);
            return;
        }
        messages.send(operator, Keys.ZONE_WAND_GIVEN);
    }

    public void define(Player operator, String id) {
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(id, "id");
        if (refusedBecauseOff(operator)) {
            return;
        }
        Optional<Cuboid> marked = selections.of(operator.getUniqueId()).box();
        if (marked.isEmpty()) {
            messages.send(operator, Keys.ZONE_SELECTION_EMPTY);
            return;
        }
        String name = id.trim().toLowerCase(Locale.ROOT);
        Zone existing = zones.byId(name).orElse(null);
        Zone zone = new Zone(
                name,
                existing == null ? Map.of("", name) : existing.names(),
                existing == null ? Map.of("", "") : existing.descriptions(),
                existing == null ? "beacon" : existing.icon(),
                marked.get(),
                existing == null ? Map.of() : existing.multipliers(),
                existing == null ? List.of() : existing.requirements(),
                existing == null ? Renewal.NONE : existing.renewal());
        write(
                operator,
                zone,
                Keys.ZONE_DEFINED,
                Text.placeholder("blocks", String.valueOf(zone.box().volume())));
    }

    public boolean defineByAsking(Player operator) {
        Objects.requireNonNull(operator, "operator");
        if (!dialogs.canAsk() || refusedBecauseOff(operator)) {
            return false;
        }
        if (selections.of(operator.getUniqueId()).box().isEmpty()) {
            messages.send(operator, Keys.ZONE_SELECTION_EMPTY);
            return true;
        }
        dialogs.askForZoneName(operator, name -> {
            if (!name.isBlank()) {
                define(operator, name);
            }
        });
        return true;
    }

    public void delete(CommandSender to, String id) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(id, "id");
        String name = id.trim().toLowerCase(Locale.ROOT);
        if (zones.byId(name).isEmpty()) {
            messages.send(to, Keys.ZONE_UNKNOWN, Text.placeholder("input", id));
            return;
        }
        int forgotten = owed.forgetZone(name);
        zones.delete(name);
        messages.send(
                to,
                Keys.ZONE_DELETED,
                Text.placeholder("zone", name),
                Text.placeholder("blocks", String.valueOf(forgotten)));
    }

    public void list(CommandSender to) {
        Objects.requireNonNull(to, "to");
        List<Zone> all = zones.all();
        if (all.isEmpty()) {
            messages.send(to, Keys.ZONE_LIST_EMPTY);
            return;
        }
        messages.send(to, Keys.ZONE_LIST_HEADER);
        for (Zone zone : all) {
            messages.send(
                    to,
                    Keys.ZONE_LIST_LINE,
                    Text.placeholder("zone", zone.id()),
                    Text.placeholder("blocks", String.valueOf(zone.box().volume())),
                    Text.placeholder("world", zone.box().world()),
                    Text.placeholder("money_amount", PaymentFeedback.format(zone.multiplierOf(Currency.MONEY))));
        }
    }

    public void addRequirement(CommandSender to, String id, String requirement) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(requirement, "requirement");
        Optional<Zone> found = zones.byId(id.trim().toLowerCase(Locale.ROOT));
        if (found.isEmpty()) {
            messages.send(to, Keys.ZONE_UNKNOWN, Text.placeholder("input", id));
            return;
        }
        Zone zone = found.get();
        List<String> lines = new ArrayList<>(zone.requirements());
        lines.add(requirement);
        write(
                to,
                withRequirements(zone, lines),
                Keys.ZONE_REQUIREMENT_ADDED,
                Text.placeholder("requirement", requirement));
    }

    public void clearRequirements(CommandSender to, String id) {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(id, "id");
        Optional<Zone> found = zones.byId(id.trim().toLowerCase(Locale.ROOT));
        if (found.isEmpty()) {
            messages.send(to, Keys.ZONE_UNKNOWN, Text.placeholder("input", id));
            return;
        }
        write(to, withRequirements(found.get(), List.of()), Keys.ZONE_REQUIREMENTS_CLEARED);
    }

    public void regenerate(CommandSender to) {
        Objects.requireNonNull(to, "to");
        messages.send(to, Keys.ZONE_REGENERATED, Text.placeholder("blocks", String.valueOf(regeneration.runOnce())));
    }

    private static Zone withRequirements(Zone zone, List<String> requirements) {
        return new Zone(
                zone.id(),
                zone.names(),
                zone.descriptions(),
                zone.icon(),
                zone.box(),
                zone.multipliers(),
                requirements,
                zone.renewal());
    }

    private void write(CommandSender to, Zone zone, Keys said, TagResolver... extra) {
        try {
            zones.save(zone);
        } catch (RuntimeException unwritable) {
            logger.error("Cannot write the zone {}", zone.id(), unwritable);
            messages.send(to, Keys.ZONE_WRITE_FAILED);
            return;
        }
        List<TagResolver> placeholders = new ArrayList<>();
        placeholders.add(Text.placeholder("zone", zone.id()));
        placeholders.add(Text.placeholder("file", "zones/" + zone.id() + ".conf"));
        placeholders.addAll(List.of(extra));
        messages.send(to, said, placeholders.toArray(new TagResolver[0]));
    }

    private boolean refusedBecauseOff(CommandSender to) {
        if (settings.get().enabled()) {
            return false;
        }
        messages.send(to, Keys.ZONE_DISABLED);
        return true;
    }
}
