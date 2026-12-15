package com.uxplima.jobs.adapter.outbound;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.jobs.adapter.outbound.config.ContractFiles;
import com.uxplima.jobs.adapter.outbound.config.JobFiles;
import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.JobId;

public final class ContractsCatalogue implements ContractCatalogue {

    public static final List<String> SHIPPED = List.of("evening-shift", "weekend-crew");

    private static final String RESOURCE_FOLDER = "contracts/";

    private final Path folder;
    private final CurrencyCheck currencies;

    private volatile Map<String, Contract> contracts;

    public ContractsCatalogue(Path folder) {
        this(folder, CurrencyCheck.none());
    }

    public ContractsCatalogue(Path folder, CurrencyCheck currencies) {
        this.folder = Objects.requireNonNull(folder, "folder");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.contracts = ContractFiles.loadAll(folder, currencies);
    }

    @Override
    public Optional<Contract> byId(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(contracts.get(id.toLowerCase(Locale.ROOT)));
    }

    @Override
    public Collection<Contract> all() {
        return contracts.values();
    }

    @Override
    public Collection<Contract> forJob(JobId job) {
        Objects.requireNonNull(job, "job");
        return contracts.values().stream()
                .filter(contract -> contract.job().equals(job))
                .toList();
    }

    public void reload() {
        this.contracts = ContractFiles.loadAll(folder, currencies);
    }

    public static void writeShippedFiles(Path folder, ClassLoader classLoader) throws IOException {
        Objects.requireNonNull(folder, "folder");
        Objects.requireNonNull(classLoader, "classLoader");
        Files.createDirectories(folder);
        try (var files = Files.list(folder)) {
            if (files.anyMatch(file -> file.getFileName().toString().endsWith(JobFiles.SUFFIX))) {
                return;
            }
        }
        for (String contract : SHIPPED) {
            String resource = RESOURCE_FOLDER + contract + JobFiles.SUFFIX;
            try (InputStream shipped = classLoader.getResourceAsStream(resource)) {
                if (shipped == null) {
                    throw new IOException("the jar does not carry " + resource);
                }
                Files.copy(shipped, folder.resolve(contract + JobFiles.SUFFIX), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
}
