package com.uxplima.jobs.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Job;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class JobSuggestions implements SuggestionSource {

    public static final String KEY = "jobs";

    private final JobCatalogue catalogue;

    public JobSuggestions(JobCatalogue catalogue) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Job job : catalogue.all()) {
            if (job.id().value().startsWith(typed)) {
                builder.suggest(job.id().value());
            }
        }
        return builder.buildFuture();
    }
}
