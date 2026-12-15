package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.spongepowered.configurate.ConfigurationNode;

final class Section {

    private final Path file;
    private final String path;
    private final ConfigurationNode node;

    private Section(Path file, String path, ConfigurationNode node) {
        this.file = file;
        this.path = path;
        this.node = node;
    }

    static Section root(Path file, ConfigurationNode node) {
        return new Section(Objects.requireNonNull(file, "file"), "", Objects.requireNonNull(node, "node"));
    }

    Path file() {
        return file;
    }

    String path() {
        return path;
    }

    boolean exists() {
        return !node.virtual() && !node.empty();
    }

    boolean has(String key) {
        ConfigurationNode child = node.node(key);
        return !child.virtual() && child.raw() != null;
    }

    Section child(String key) {
        return new Section(file, path.isEmpty() ? key : path + "." + key, node.node(key));
    }

    List<String> keys() {
        List<String> found = new ArrayList<>();
        node.childrenMap().keySet().forEach(raw -> found.add(String.valueOf(raw)));
        found.sort(String::compareTo);
        return found;
    }

    void allowOnly(Collection<String> valid) {
        for (String key : keys()) {
            if (valid.contains(key)) {
                continue;
            }
            String reason = NearestKey.of(key, valid)
                    .map(nearest -> "no key is called " + key + ", did you mean " + nearest)
                    .orElseGet(() -> "no key is called " + key + ", the keys here are " + String.join(", ", valid));
            throw fail(key, reason);
        }
    }

    String string(String key, String fallback) {
        String value = node.node(key).getString();
        return value == null ? fallback : value;
    }

    String requiredString(String key) {
        String value = node.node(key).getString();
        if (value == null || value.isBlank()) {
            throw fail(key, "this key is required and the file does not write it");
        }
        return value;
    }

    double number(String key, double fallback) {
        ConfigurationNode child = node.node(key);
        if (child.virtual() || child.raw() == null) {
            return fallback;
        }
        double value = child.getDouble(Double.NaN);
        if (Double.isNaN(value)) {
            throw fail(key, "a number was expected and the file writes " + child.raw());
        }
        return value;
    }

    int count(String key, int fallback) {
        double value = number(key, fallback);
        if (value != Math.floor(value)) {
            throw fail(key, "a whole number was expected and the file writes " + value);
        }
        return (int) value;
    }

    boolean flag(String key, boolean fallback) {
        ConfigurationNode child = node.node(key);
        return (child.virtual() || child.raw() == null) ? fallback : child.getBoolean(fallback);
    }

    List<String> lines(String key) {
        ConfigurationNode child = node.node(key);
        if (child.virtual() || child.raw() == null) {
            return List.of();
        }
        try {
            List<String> found = child.getList(String.class);
            return found == null ? List.of() : List.copyOf(found);
        } catch (org.spongepowered.configurate.serialize.SerializationException malformed) {
            throw fail(key, "a list of lines was expected", malformed);
        }
    }

    Map<String, String> strings() {
        Map<String, String> found = new LinkedHashMap<>();
        for (String key : keys()) {
            String value = node.node(key).getString();
            if (value != null) {
                found.put(key.toLowerCase(Locale.ROOT), value);
            }
        }
        return found;
    }

    Optional<String> selfString() {
        return Optional.ofNullable(node.getString());
    }

    Optional<Map<String, String>> named(String sharedTag) {
        return selfString().flatMap(written -> ContentLines.named(written, sharedTag));
    }

    ConfigException refusing(String key, RuntimeException impossible) {
        String reason = impossible.getMessage();
        return fail(key, reason == null ? impossible.toString() : reason, impossible);
    }

    ConfigException refusing(RuntimeException impossible) {
        String reason = impossible.getMessage();
        return new ConfigException(file, path, reason == null ? impossible.toString() : reason, impossible);
    }

    ConfigException fail(String key, String reason) {
        return new ConfigException(file, path.isEmpty() ? key : path + "." + key, reason);
    }

    ConfigException fail(String key, String reason, Throwable cause) {
        return new ConfigException(file, path.isEmpty() ? key : path + "." + key, reason, cause);
    }

    ConfigException failHere(String reason) {
        return new ConfigException(file, path, reason);
    }
}
