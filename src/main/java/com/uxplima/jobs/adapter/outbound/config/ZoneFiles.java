package com.uxplima.jobs.adapter.outbound.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import com.uxplima.jobs.domain.Cuboid;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Renewal;
import com.uxplima.jobs.domain.Zone;
import com.uxplima.uxmlib.config.HoconConfig;

public final class ZoneFiles {

    private static final List<String> ZONE =
            List.of("name", "description", "icon", "box", "multipliers", "requirements", "renewable");
    private static final List<String> BOX = List.of("world", "min-x", "min-y", "min-z", "max-x", "max-y", "max-z");
    private static final List<String> RENEWABLE = List.of("blocks", "fallback", "reset-seconds", "drops");

    private static final String NEW_LINE = "\n";

    private static final String HEADER = """
            # A work zone, written by the wand.
            #
            # This file is re-written whole every time the zone is defined again, so a comment you add
            # here does not survive a redefine. Everything else does: edit any value and reload.
            #
            #   name          what a menu calls it. Write a block of language tags for a name per language
            #   description   the line under the name
            #   icon          the material a menu draws it with
            #   box           where it is. The wand wrote these six numbers and both corners are inside
            #   multipliers   what work inside is worth, per currency. Zero is a no pay zone and a number
            #                 above one is a bonus. A zone is a bonus layer and never a gate: nothing
            #                 anywhere pays less merely for being outside one
            #   requirements  what a player must pass to be paid inside it, one uxmlib-condition per line
            #   renewable     the blocks the zone owes back, what stands in the hole, how long it stands
            #                 and whether the break drops anything. An empty block list owes nothing
            #
            # Delete this file to delete the zone, or use the delete branch of the admin command.

            """;

    private ZoneFiles() {}

    public static Map<String, Zone> loadAll(Path folder) {
        Objects.requireNonNull(folder, "folder");
        if (!Files.isDirectory(folder)) {
            return Map.of();
        }
        Map<String, Zone> found = new LinkedHashMap<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(ZoneFiles::isZoneFile).sorted().toList()) {
                Zone zone = load(file);
                found.put(zone.id(), zone);
            }
        } catch (IOException unreadable) {
            throw new ConfigException(folder, "", "the zones folder could not be read", unreadable);
        }
        return Map.copyOf(found);
    }

    public static Zone load(Path file) {
        Objects.requireNonNull(file, "file");
        String stem = file.getFileName().toString();
        stem = stem.substring(0, stem.length() - JobFiles.SUFFIX.length()).toLowerCase(Locale.ROOT);
        Section root = Section.root(file, HoconConfig.load(file).root());
        root.allowOnly(ZONE);
        Section box = root.child("box");
        box.allowOnly(BOX);
        try {
            return new Zone(
                    stem,
                    translations(root.child("name"), stem),
                    translations(root.child("description"), ""),
                    root.string("icon", "beacon"),
                    Cuboid.between(
                            box.requiredString("world"),
                            box.count("min-x", 0),
                            box.count("min-y", 0),
                            box.count("min-z", 0),
                            box.count("max-x", 0),
                            box.count("max-y", 0),
                            box.count("max-z", 0)),
                    multipliers(root.child("multipliers")),
                    root.lines("requirements"),
                    renewal(root.child("renewable")));
        } catch (IllegalArgumentException impossible) {
            throw root.refusing(impossible);
        }
    }

    public static void save(Path folder, Zone zone) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(zone, "zone");
        Path file = folder.resolve(zone.id() + JobFiles.SUFFIX);
        Path partial = folder.resolve(zone.id() + JobFiles.SUFFIX + ".writing");
        try {
            Files.createDirectories(folder);
            Files.writeString(partial, body(zone), StandardCharsets.UTF_8);
            Files.move(partial, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException unwritable) {
            throw new ConfigException(file, "", "the zone could not be written", unwritable);
        }
    }

    public static boolean delete(Path folder, String id) {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(id, "id");
        Path file = folder.resolve(id.toLowerCase(Locale.ROOT) + JobFiles.SUFFIX);
        try {
            return Files.deleteIfExists(file);
        } catch (IOException unremovable) {
            throw new ConfigException(file, "", "the zone could not be deleted", unremovable);
        }
    }

    private static String body(Zone zone) {
        StringBuilder text = new StringBuilder(HEADER);
        text.append("name        = ").append(quoted(zone.nameIn(""))).append(NEW_LINE);
        text.append("description = ")
                .append(quoted(zone.descriptions().getOrDefault("", "")))
                .append(NEW_LINE);
        text.append("icon        = ").append(quoted(zone.icon())).append(NEW_LINE);
        text.append(NEW_LINE);
        Cuboid box = zone.box();
        text.append("box {").append(NEW_LINE);
        text.append("  world = ").append(quoted(box.world())).append(NEW_LINE);
        text.append("  min-x = ").append(box.minX()).append(NEW_LINE);
        text.append("  min-y = ").append(box.minY()).append(NEW_LINE);
        text.append("  min-z = ").append(box.minZ()).append(NEW_LINE);
        text.append("  max-x = ").append(box.maxX()).append(NEW_LINE);
        text.append("  max-y = ").append(box.maxY()).append(NEW_LINE);
        text.append("  max-z = ").append(box.maxZ()).append(NEW_LINE);
        text.append("}").append(NEW_LINE).append(NEW_LINE);
        text.append("multipliers {").append(NEW_LINE);
        for (Currency currency : Currency.values()) {
            text.append("  ")
                    .append(currency.id())
                    .append(" = ")
                    .append(zone.multiplierOf(currency))
                    .append(NEW_LINE);
        }
        text.append("}").append(NEW_LINE).append(NEW_LINE);
        text.append("requirements = [").append(NEW_LINE);
        for (String line : zone.requirements()) {
            text.append("  ").append(quoted(line)).append(NEW_LINE);
        }
        text.append("]").append(NEW_LINE).append(NEW_LINE);
        text.append(renewableBlock(zone.renewal()));
        return text.toString();
    }

    private static String renewableBlock(Renewal renewal) {
        StringBuilder text = new StringBuilder("renewable {").append(NEW_LINE);
        text.append("  blocks = [").append(NEW_LINE);
        for (String material : renewal.materials()) {
            text.append("    ").append(quoted(material)).append(NEW_LINE);
        }
        text.append("  ]").append(NEW_LINE);
        text.append("  fallback      = ")
                .append(quoted(renewal.fallbackMaterial()))
                .append(NEW_LINE);
        text.append("  reset-seconds = ")
                .append(Math.max(1, renewal.resetMillis() / 1000))
                .append(NEW_LINE);
        text.append("  drops         = ").append(renewal.drops()).append(NEW_LINE);
        text.append("}").append(NEW_LINE);
        return text.toString();
    }

    private static String quoted(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static boolean isZoneFile(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().endsWith(JobFiles.SUFFIX);
    }

    private static Map<String, String> translations(Section block, String fallback) {
        Optional<Map<String, String>> named = block.named("");
        if (named.isPresent()) {
            return named.get();
        }
        Map<String, String> found = new LinkedHashMap<>();
        block.selfString().ifPresent(plain -> found.put("", plain));
        if (found.isEmpty()) {
            block.strings().forEach((tag, value) -> found.put(tag.equals("default") ? "" : tag, value));
        }
        found.putIfAbsent("", fallback);
        return Map.copyOf(found);
    }

    private static Renewal renewal(Section block) {
        if (!block.exists()) {
            return Renewal.NONE;
        }
        block.allowOnly(RENEWABLE);
        try {
            return new Renewal(
                    new LinkedHashSet<>(block.lines("blocks")),
                    block.string("fallback", ""),
                    (long) (block.number("reset-seconds", 60) * 1000),
                    block.flag("drops", true));
        } catch (IllegalArgumentException impossible) {
            throw block.refusing(impossible);
        }
    }

    private static Map<Currency, Double> multipliers(Section block) {
        if (!block.exists()) {
            return Map.of();
        }
        List<String> words = new ArrayList<>();
        for (Currency currency : Currency.values()) {
            words.add(currency.id());
        }
        block.allowOnly(words);
        Map<Currency, Double> found = new EnumMap<>(Currency.class);
        for (String word : block.keys()) {
            Currency.byId(word).ifPresent(currency -> found.put(currency, block.number(word, 1.0)));
        }
        return found;
    }
}
