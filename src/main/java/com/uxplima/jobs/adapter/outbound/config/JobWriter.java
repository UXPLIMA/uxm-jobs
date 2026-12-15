package com.uxplima.jobs.adapter.outbound.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import com.uxplima.jobs.domain.JobId;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.hocon.HoconConfigurationLoader;

public final class JobWriter {

    public static final String TEMPLATE = "editor/new-job.conf";

    private static final String SUFFIX = ".conf";

    private final Path folder;
    private final ClassLoader resources;
    private final Consumer<String> problems;

    public JobWriter(Path folder, ClassLoader resources, Consumer<String> problems) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.problems = Objects.requireNonNull(problems, "problems");
    }

    public boolean exists(JobId id) {
        Objects.requireNonNull(id, "id");
        return Files.isRegularFile(fileOf(id));
    }

    public boolean create(JobId id) {
        Objects.requireNonNull(id, "id");
        Path file = fileOf(id);
        if (Files.isRegularFile(file)) {
            return false;
        }
        try (InputStream template = resources.getResourceAsStream(TEMPLATE)) {
            if (template == null) {
                problems.accept("the job template " + TEMPLATE + " is not in the jar");
                return false;
            }
            Files.createDirectories(folder);
            Files.copy(template, file, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException unwritable) {
            problems.accept("the job file " + file + " could not be written: " + unwritable.getMessage());
            return false;
        }
    }

    public boolean write(JobId id, Map<String, Object> values) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(values, "values");
        return edit(id, root -> {
            for (Map.Entry<String, Object> entry : values.entrySet()) {
                ConfigurationNode node = root.node((Object[]) entry.getKey().split("\\.", -1));
                Object value = entry.getValue();
                node.raw(value instanceof String written && written.isBlank() ? null : value);
            }
        });
    }

    public boolean delete(JobId id) {
        Objects.requireNonNull(id, "id");
        Path file = fileOf(id);
        try {
            return Files.deleteIfExists(file);
        } catch (IOException undeletable) {
            problems.accept("the job file " + file + " could not be deleted: " + undeletable.getMessage());
            return false;
        }
    }

    private boolean edit(JobId id, Change change) {
        Path file = fileOf(id);
        HoconConfigurationLoader loader =
                HoconConfigurationLoader.builder().path(file).build();
        try {
            ConfigurationNode root = loader.load();
            change.apply(root);
            loader.save(root);
            return true;
        } catch (ConfigurateException | IllegalStateException unwritable) {
            problems.accept("the job file " + file + " could not be written: " + unwritable.getMessage());
            return false;
        }
    }

    private Path fileOf(JobId id) {
        return folder.resolve(id.value() + SUFFIX);
    }

    @FunctionalInterface
    private interface Change {

        void apply(ConfigurationNode root) throws ConfigurateException;
    }
}
