package com.uxplima.jobs.adapter.outbound;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.jobs.adapter.outbound.config.JobFiles;
import com.uxplima.jobs.adapter.outbound.config.TitleFiles;
import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.Titles;

public final class JobsCatalogue implements JobCatalogue {

    public static final List<String> SHIPPED =
            List.of("miner", "woodcutter", "farmer", "fisherman", "hunter", "builder", "smith", "enchanter");

    private static final String RESOURCE_FOLDER = "jobs/";

    private final Path folder;
    private final Path titleFile;
    private final CurrencyCheck currencies;

    private volatile Map<JobId, Job> jobs;

    private volatile Titles titles;

    public JobsCatalogue(Path folder, Path titleFile) {
        this(folder, titleFile, CurrencyCheck.none());
    }

    public JobsCatalogue(Path folder, Path titleFile, CurrencyCheck currencies) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.titleFile = Objects.requireNonNull(titleFile, "titleFile");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.jobs = JobFiles.loadAll(folder, currencies);
        this.titles = TitleFiles.load(titleFile);
    }

    public Titles titles() {
        return titles;
    }

    @Override
    public Optional<Job> byId(JobId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(jobs.get(id));
    }

    @Override
    public Collection<Job> all() {
        return jobs.values();
    }

    @Override
    public Map<JobId, Job> asMap() {
        return jobs;
    }

    public void reload() {
        this.jobs = JobFiles.loadAll(folder, currencies);
        this.titles = TitleFiles.load(titleFile);
    }

    public static void writeShippedFiles(Path folder, ClassLoader classLoader) throws IOException {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(classLoader, "classLoader");
        Files.createDirectories(folder);
        if (!isEmpty(folder)) {
            return;
        }
        for (String job : SHIPPED) {
            String resource = RESOURCE_FOLDER + job + JobFiles.SUFFIX;
            try (InputStream shipped = classLoader.getResourceAsStream(resource)) {
                if (shipped == null) {
                    throw new IOException("the jar does not carry " + resource);
                }
                Files.copy(shipped, folder.resolve(job + JobFiles.SUFFIX), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static boolean isEmpty(Path folder) throws IOException {
        try (var files = Files.list(folder)) {
            return files.noneMatch(file -> file.getFileName().toString().endsWith(JobFiles.SUFFIX));
        }
    }
}
