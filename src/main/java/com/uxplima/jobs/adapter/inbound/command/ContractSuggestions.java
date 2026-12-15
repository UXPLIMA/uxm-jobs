package com.uxplima.jobs.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class ContractSuggestions implements SuggestionSource {

    public static final String KEY = "contracts";

    private final ContractCatalogue contracts;

    public ContractSuggestions(ContractCatalogue contracts) {
        this.contracts = Objects.requireNonNull(contracts, "contracts");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Contract contract : contracts.all()) {
            if (contract.id().startsWith(typed)) {
                builder.suggest(contract.id());
            }
        }
        return builder.buildFuture();
    }
}
