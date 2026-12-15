package com.uxplima.jobs.adapter.outbound.config;

import java.nio.file.Path;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class ConfigException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final Path file;
    private final String key;

    public ConfigException(Path file, String key, String reason) {
        this(file, key, reason, null);
    }

    public ConfigException(Path file, String key, String reason, @Nullable Throwable cause) {
        super(describe(file, key, reason), cause);
        this.file = Objects.requireNonNull(file, "file");
        this.key = Objects.requireNonNull(key, "key");
    }

    public Path file() {
        return file;
    }

    public String key() {
        return key;
    }

    private static String describe(Path file, String key, String reason) {
        Objects.requireNonNull(reason, "reason");
        String where = key.isEmpty() ? file.getFileName().toString() : file.getFileName() + " at " + key;
        return where + ": " + reason;
    }
}
