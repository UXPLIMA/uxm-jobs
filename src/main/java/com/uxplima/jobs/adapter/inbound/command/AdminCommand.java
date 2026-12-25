package com.uxplima.jobs.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;

import com.uxplima.jobs.adapter.inbound.gui.ContractMenus;
import com.uxplima.jobs.adapter.inbound.gui.JobEditor;
import com.uxplima.jobs.adapter.inbound.listener.JobSignListener;
import com.uxplima.jobs.adapter.inbound.listener.ZoneWandListener;
import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.SignBoards;
import com.uxplima.jobs.application.ResetPlayer;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthLines;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmjobs", description = "Manage the jobs")
public final class AdminCommand {

    public static final String KEY = "uxmjobs";

    private final PluginSettings settings;
    private final ResetPlayer reset;
    private final Messages messages;
    private final LanguageChoices choices;
    private final String version;
    private final AdminActions actions;
    private final ZoneActions zones;
    private final ContractMenus reportWindow;
    private final PayoutReport report;
    private final SignBoards signWall;

    @Nullable private final JobEditor editor;

    private final Runnable reloadEverything;

    private final java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health;

    private final com.uxplima.uxmlib.scheduler.Scheduler scheduler;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            LanguageChoices choices,
            String version,
            AdminActions actions,
            ZoneActions zones,
            ContractMenus reportWindow,
            PayoutReport report,
            SignBoards signWall,
            @Nullable JobEditor editor,
            Runnable reloadEverything,
            java.util.function.Supplier<java.util.List<com.uxplima.uxmlib.health.HealthCheck>> health,
            com.uxplima.uxmlib.scheduler.Scheduler scheduler,
            ResetPlayer reset) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.reset = Objects.requireNonNull(reset, "reset");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.choices = Objects.requireNonNull(choices, "choices");
        this.version = Objects.requireNonNull(version, "version");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.zones = Objects.requireNonNull(zones, "zones");
        this.reportWindow = Objects.requireNonNull(reportWindow, "reportWindow");
        this.report = Objects.requireNonNull(report, "report");
        this.signWall = Objects.requireNonNull(signWall, "signWall");
        this.editor = editor;
        this.reloadEverything = Objects.requireNonNull(reloadEverything, "reloadEverything");
        this.health = Objects.requireNonNull(health, "health");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Subcommand("")
    @Permission("uxmjobs.admin.version")
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "editor", fallbackName = "editor", description = "Open the editor")
    @Permission("uxmjobs.admin.editor")
    @PlayerOnly
    public void editor(Sender sender) {
        if (editor == null) {
            messages.send(sender.bukkit(), Keys.EDITOR_OFF);
            return;
        }
        sender.player().ifPresent(editor::open);
    }

    @FromConfig(value = "doctor", fallbackName = "doctor", description = "Check the plugin and list any problem")
    @Permission("uxmjobs.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        HealthLines lines = new HealthLines(messages, Keys.DOCTOR_CHECKS);
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.component("check", lines.name(sender.bukkit(), entry)),
                    Text.component("said", lines.said(sender.bukkit(), entry)));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Reload the config and content files")
    @Permission("uxmjobs.admin.reload")
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
            reloadEverything.run();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Show the plugin version")
    @Permission("uxmjobs.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "experience", fallbackName = "experience", description = "Give a player job experience")
    @Permission("uxmjobs.admin.experience")
    public void experience(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job,
            @Arg("amount") double amount) {
        actions.giveExperience(sender.bukkit(), player, job, amount);
    }

    @FromConfig(value = "setlevel", fallbackName = "setlevel", description = "Set a player's job level")
    @Permission("uxmjobs.admin.setlevel")
    public void setLevel(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job,
            @Arg(value = "level", min = 1) int level) {
        actions.setLevel(sender.bukkit(), player, job, level);
    }

    @FromConfig(value = "admin-points", fallbackName = "points", description = "Give a player job points")
    @Permission("uxmjobs.admin.points")
    public void points(
            Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player, @Arg("amount") double amount) {
        actions.givePoints(sender.bukkit(), player, amount);
    }

    @FromConfig(value = "reset", fallbackName = "reset", description = "Reset a player's jobs")
    @Permission("uxmjobs.admin.reset")
    public void reset(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player) {
        scheduler.async(() -> reset.reset(player)
                .ifPresentOrElse(
                        erased -> messages.send(
                                sender.bukkit(), Keys.ADMIN_PLAYER_RESET, Text.placeholder("player", erased)),
                        () -> messages.send(
                                sender.bukkit(), Keys.ADMIN_UNKNOWN_PLAYER, Text.placeholder("input", player))));
    }

    @FromConfig(value = "boost-start", fallbackName = "boost start", description = "Start a boost for the whole server")
    @Permission("uxmjobs.admin.boost")
    public void startBoost(
            Sender sender,
            @Arg(value = "multiplier", min = 0) double multiplier,
            @Arg(value = "minutes", min = 1) int minutes) {
        actions.startBooster(sender.bukkit(), multiplier, minutes);
    }

    @FromConfig(value = "boost-stop", fallbackName = "boost stop", description = "Stop the server boost")
    @Permission("uxmjobs.admin.boost")
    public void stopBoost(Sender sender) {
        actions.stopBooster(sender.bukkit());
    }

    @FromConfig(
            value = "preview",
            fallbackName = "preview",
            description = "Show what a job pays at levels 1, 10, 50 and 100")
    @Permission("uxmjobs.admin.preview")
    public void preview(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        actions.preview(sender.bukkit(), job);
    }

    @FromConfig(
            value = "report",
            fallbackName = "report",
            description = "Show how much money jobs paid out, and for what")
    @Permission("uxmjobs.admin.report")
    public void report(Sender sender) {
        report.refresh();
        actions.report(sender.bukkit(), settings.current().report().windowMillis());
    }

    @FromConfig(value = "report-menu", fallbackName = "report menu", description = "Open the payout report as a menu")
    @Permission("uxmjobs.admin.report")
    @PlayerOnly
    public void reportMenu(Sender sender) {
        reportWindow.openReport(player(sender));
    }

    @FromConfig(value = "alerts", fallbackName = "alerts", description = "List players who earn far more than the rest")
    @Permission("uxmjobs.admin.report")
    public void alerts(Sender sender) {
        PluginSettings.Report report = settings.current().report();
        actions.alerts(sender.bukkit(), report.windowMillis(), report.alertMultiple(), report.alertMinimumSample());
    }

    @FromConfig(value = "sign-update", fallbackName = "sign update", description = "Refresh every job sign")
    @Permission(JobSignListener.PERMISSION)
    public void signUpdate(Sender sender) {
        signWall.redrawAllSoon(count ->
                messages.send(sender.bukkit(), Keys.SIGN_UPDATED, Text.placeholder("signs", String.valueOf(count))));
    }

    @FromConfig(value = "prune", fallbackName = "prune", description = "Delete records past their keep time")
    @Permission("uxmjobs.admin.prune")
    public void prune(Sender sender) {
        PluginSettings.Retention retention = settings.current().retention();
        actions.prune(sender.bukkit(), retention.ledgerMillis(), retention.decayMillis(), retention.payoutMillis());
    }

    @FromConfig(
            value = "inspect",
            fallbackName = "inspect",
            description = "Show the name a price table uses for what you look at")
    @Permission("uxmjobs.admin.inspect")
    @PlayerOnly
    public void inspect(Sender sender) {
        actions.inspect(player(sender));
    }

    @FromConfig(value = "zone-wand", fallbackName = "zone wand", description = "Get the zone wand")
    @Permission(ZoneWandListener.PERMISSION)
    @PlayerOnly
    public void zoneWand(Sender sender) {
        zones.giveWand(player(sender));
    }

    @FromConfig(
            value = "zone-define",
            fallbackName = "zone define",
            description = "Make a zone from the corners you marked")
    @Permission(ZoneWandListener.PERMISSION)
    @PlayerOnly
    public void zoneDefine(Sender sender, @Arg("zone") String zone) {
        zones.define(player(sender), zone);
    }

    @FromConfig(
            value = "zone-name",
            fallbackName = "zone name",
            description = "Make a zone and type its name in a window")
    @Permission(ZoneWandListener.PERMISSION)
    @PlayerOnly
    public void zoneName(Sender sender) {
        Player operator = player(sender);
        if (!zones.defineByAsking(operator)) {
            messages.send(operator, Keys.ZONE_ASK_UNSUPPORTED);
        }
    }

    @FromConfig(
            value = "zone-delete",
            fallbackName = "zone delete",
            description = "Delete a zone and put its blocks back")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneDelete(Sender sender, @Arg("zone") String zone) {
        zones.delete(sender.bukkit(), zone);
    }

    @FromConfig(
            value = "zone-list",
            fallbackName = "zone list",
            description = "List the zones with their size and bonus")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneList(Sender sender) {
        zones.list(sender.bukkit());
    }

    @FromConfig(
            value = "zone-requirement",
            fallbackName = "zone requirement",
            description = "Add a requirement for a zone's bonus")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRequirement(
            Sender sender, @Arg("zone") String zone, @Arg(value = "requirement", greedy = true) String requirement) {
        zones.addRequirement(sender.bukkit(), zone, requirement);
    }

    @FromConfig(
            value = "zone-requirements-clear",
            fallbackName = "zone requirements clear",
            description = "Remove every requirement of a zone")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRequirementsClear(Sender sender, @Arg("zone") String zone) {
        zones.clearRequirements(sender.bukkit(), zone);
    }

    @FromConfig(
            value = "zone-regenerate",
            fallbackName = "zone regenerate",
            description = "Put back the blocks that are due now")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRegenerate(Sender sender) {
        zones.regenerate(sender.bukkit());
    }

    @FromConfig(value = "lang", fallbackName = "lang", description = "Show your language and the ones you can pick")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @FromConfig(value = "lang-set", fallbackName = "lang set", description = "Choose the language you read")
    @PlayerOnly
    public void setLanguage(Sender sender, @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        Optional<Locale> wanted = choices.parse(language);
        if (wanted.isEmpty()) {
            messages.send(
                    player,
                    Keys.LANGUAGE_UNKNOWN,
                    Text.placeholder("input", language),
                    Text.component("languages", available(player)));
            return;
        }
        Locale locale = wanted.get();
        if (locale.equals(messages.localeOf(player))) {
            messages.send(player, Keys.LANGUAGE_ALREADY, Text.placeholder("language", LanguageNames.of(locale)));
            return;
        }
        choices.choose(player.getUniqueId(), locale);
        messages.send(player, Keys.LANGUAGE_CHANGED, Text.placeholder("language", LanguageNames.of(locale)));
    }

    @FromConfig(value = "lang-reset", fallbackName = "lang reset", description = "Go back to your game's language")
    @PlayerOnly
    public void resetLanguage(Sender sender) {
        Player player = player(sender);
        if (refusedBecauseForced(player)) {
            return;
        }
        choices.reset(player.getUniqueId());
        messages.send(player, Keys.LANGUAGE_RESET);
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set another player's language")
    @Permission("uxmjobs.admin.language")
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer().set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear another player's language choice")
    @Permission("uxmjobs.admin.language")
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer().reset(sender.bukkit(), name);
    }

    private LanguageOfAnotherPlayer anotherPlayer() {
        return new LanguageOfAnotherPlayer(
                messages, choices, () -> settings.current().language().forcedLocale());
    }

    private Component available(Player player) {
        Component separator = messages.render(player, Keys.LANGUAGE_SEPARATOR);
        return Component.join(
                JoinConfiguration.separator(separator),
                choices.available().stream()
                        .map(locale -> Component.text(LanguageNames.of(locale)))
                        .toList());
    }

    private boolean refusedBecauseForced(Player player) {
        Optional<Locale> forced = settings.current().language().forcedLocale();
        if (forced.isEmpty()) {
            return false;
        }
        messages.send(player, Keys.LANGUAGE_FORCED, Text.placeholder("language", LanguageNames.of(forced.get())));
        return true;
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
