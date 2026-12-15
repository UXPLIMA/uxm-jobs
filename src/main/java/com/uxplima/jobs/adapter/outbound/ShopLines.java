package com.uxplima.jobs.adapter.outbound;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.jobs.adapter.outbound.config.ShopFiles;
import com.uxplima.jobs.adapter.outbound.economy.CurrencyCheck;
import com.uxplima.jobs.application.port.ShopCatalogue;
import com.uxplima.jobs.domain.ShopEntry;

public final class ShopLines implements ShopCatalogue {

    private final Path file;
    private final CurrencyCheck currencies;

    private volatile List<ShopEntry> lines;

    public ShopLines(Path file) {
        this(file, CurrencyCheck.none());
    }

    public ShopLines(Path file, CurrencyCheck currencies) {
        this.file = Objects.requireNonNull(file, "file");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.lines = ShopFiles.load(file, currencies);
    }

    @Override
    public Optional<ShopEntry> byId(String id) {
        Objects.requireNonNull(id, "id");
        String wanted = id.toLowerCase(Locale.ROOT);
        return lines.stream().filter(entry -> entry.id().equals(wanted)).findFirst();
    }

    @Override
    public List<ShopEntry> all() {
        return lines;
    }

    public void reload() {
        this.lines = ShopFiles.load(file, currencies);
    }
}
