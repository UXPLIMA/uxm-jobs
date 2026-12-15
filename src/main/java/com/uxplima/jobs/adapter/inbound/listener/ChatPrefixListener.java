package com.uxplima.jobs.adapter.inbound.listener;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import io.papermc.paper.event.player.AsyncChatEvent;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class ChatPrefixListener implements Listener {

    private final EmploymentRepository repository;
    private final JobCatalogue catalogue;
    private final Messages messages;
    private final Supplier<PluginSettings.Display> display;

    public ChatPrefixListener(
            EmploymentRepository repository,
            JobCatalogue catalogue,
            Messages messages,
            Supplier<PluginSettings.Display> display) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.display = Objects.requireNonNull(display, "display");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!display.get().chatPrefix()) {
            return;
        }
        List<JobId> held = List.copyOf(
                repository.of(event.getPlayer().getUniqueId()).employments().keySet());
        if (held.isEmpty()) {
            return;
        }
        event.renderer(
                (source, sourceDisplayName, message, viewer) -> render(held, sourceDisplayName, message, viewer));
    }

    private Component render(List<JobId> held, Component sourceDisplayName, Component message, Audience viewer) {
        String language = messages.localeOf(viewer).toLanguageTag().toLowerCase(Locale.ROOT);
        Component separator = messages.render(viewer, Keys.CHAT_PREFIX_SEPARATOR);
        Component names = Component.empty();
        for (int index = 0; index < held.size(); index++) {
            if (index > 0) {
                names = names.append(separator);
            }
            JobId id = held.get(index);
            names = names.append(Component.text(
                    catalogue.byId(id).map(job -> job.nameIn(language)).orElse(id.value())));
        }
        return messages.render(
                viewer,
                Keys.CHAT_FORMAT,
                Text.component("jobs", names),
                Text.component("name", sourceDisplayName),
                Text.component("message", message));
    }
}
