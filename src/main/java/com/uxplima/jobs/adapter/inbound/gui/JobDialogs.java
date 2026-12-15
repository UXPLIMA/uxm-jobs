package com.uxplima.jobs.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.uxmlib.gui.dialog.DialogInputScreen;
import com.uxplima.uxmlib.gui.dialog.DialogScreen;
import com.uxplima.uxmlib.text.message.Messages;

public final class JobDialogs {

    private final Messages messages;
    private final Supplier<PluginSettings.Dialogs> settings;

    public JobDialogs(Messages messages, Supplier<PluginSettings.Dialogs> settings) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public boolean available() {
        return settings.get().enabled() && DialogScreen.isSupported();
    }

    public void confirmJoin(Player player, String job, String cost, Runnable onYes) {
        confirm(player, Keys.DIALOG_JOIN_TITLE, Keys.DIALOG_JOIN_BODY, job, cost, onYes);
    }

    public boolean confirmsLeaving() {
        return settings.get().confirmBeforeLeaving();
    }

    public void confirmLeave(Player player, String job, String cost, String archived, Runnable onYes) {
        if (!confirmsLeaving() || !available()) {
            return;
        }
        TagResolver[] words = {
            com.uxplima.uxmlib.text.Text.placeholder("job", job),
            com.uxplima.uxmlib.text.Text.placeholder("cost", cost),
            com.uxplima.uxmlib.text.Text.placeholder("experience", archived)
        };
        screen(player, Keys.DIALOG_LEAVE_TITLE, List.of(render(player, Keys.DIALOG_LEAVE_BODY, words)), onYes);
    }

    public void confirmContract(Player player, String contract, String cost, Runnable onYes) {
        confirm(player, Keys.DIALOG_CONTRACT_TITLE, Keys.DIALOG_CONTRACT_BODY, contract, cost, onYes);
    }

    public void askForZoneName(Player player, Consumer<String> onAnswer) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(onAnswer, "onAnswer");
        if (!settings.get().enabled() || !DialogInputScreen.isSupported()) {
            return;
        }
        DialogInputScreen.create(
                        render(player, Keys.DIALOG_ZONE_TITLE),
                        "zone",
                        render(player, Keys.DIALOG_ZONE_LABEL),
                        render(player, Keys.DIALOG_BUTTON_YES),
                        render(player, Keys.DIALOG_BUTTON_NO))
                .maxLength(32)
                .prompt(player, onAnswer, () -> {});
    }

    public boolean canAsk() {
        return settings.get().enabled() && DialogInputScreen.isSupported();
    }

    private void confirm(Player player, Keys title, Keys body, String subject, String cost, Runnable onYes) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(onYes, "onYes");
        if (!available()) {
            return;
        }
        TagResolver[] words = {
            com.uxplima.uxmlib.text.Text.placeholder("subject", subject),
            com.uxplima.uxmlib.text.Text.placeholder("cost", cost)
        };
        screen(player, title, List.of(render(player, body, words)), onYes);
    }

    private void screen(Player player, Keys title, List<Component> body, Runnable onYes) {
        DialogScreen screen = DialogScreen.confirmation(
                render(player, title), render(player, Keys.DIALOG_BUTTON_YES), render(player, Keys.DIALOG_BUTTON_NO));
        body.forEach(screen::body);
        screen.yes(render(player, Keys.DIALOG_BUTTON_YES), audience -> onYes.run());
        screen.no(render(player, Keys.DIALOG_BUTTON_NO), audience -> {});
        screen.show(player);
    }

    private Component render(Player player, Keys key, TagResolver... words) {
        return messages.render(player, key, words);
    }
}
