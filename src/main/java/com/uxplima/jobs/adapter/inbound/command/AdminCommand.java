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
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageNames;
import com.uxplima.uxmlib.text.message.Messages;
import org.jspecify.annotations.Nullable;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmjobs", description = "Administer the plugin")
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

    @FromConfig(value = "editor", fallbackName = "editor", description = "Open the in game editor")
    @Permission("uxmjobs.admin.editor")
    @PlayerOnly
    public void editor(Sender sender) {
        if (editor == null) {
            messages.send(sender.bukkit(), Keys.EDITOR_OFF);
            return;
        }
        sender.player().ifPresent(editor::open);
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission("uxmjobs.admin.doctor")
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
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

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission("uxmjobs.admin.version")
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(value = "experience", fallbackName = "experience", description = "Add experience to a job")
    @Permission("uxmjobs.admin.experience")
    public void experience(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job,
            @Arg("amount") double amount) {
        actions.giveExperience(sender.bukkit(), player, job, amount);
    }

    @FromConfig(value = "setlevel", fallbackName = "setlevel", description = "Put a player at an exact level")
    @Permission("uxmjobs.admin.setlevel")
    public void setLevel(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String player,
            @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job,
            @Arg(value = "level", min = 1) int level) {
        actions.setLevel(sender.bukkit(), player, job, level);
    }

    @FromConfig(value = "admin-points", fallbackName = "points", description = "Add points")
    @Permission("uxmjobs.admin.points")
    public void points(
            Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player, @Arg("amount") double amount) {
        actions.givePoints(sender.bukkit(), player, amount);
    }

    @FromConfig(
            value = "reset",
            fallbackName = "reset",
            description = "Take a player out of every job and off every board")
    @Permission("uxmjobs.admin.reset")
    public void reset(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String player) {
        scheduler.async(() -> reset.reset(player)
                .ifPresentOrElse(
                        erased -> messages.send(
                                sender.bukkit(), Keys.ADMIN_PLAYER_RESET, Text.placeholder("player", erased)),
                        () -> messages.send(
                                sender.bukkit(), Keys.ADMIN_UNKNOWN_PLAYER, Text.placeholder("input", player))));
    }

    @FromConfig(
            value = "boost-start",
            fallbackName = "boost start",
            description = "Start a server wide boost that survives a restart")
    @Permission("uxmjobs.admin.boost")
    public void startBoost(
            Sender sender,
            @Arg(value = "multiplier", min = 0) double multiplier,
            @Arg(value = "minutes", min = 1) int minutes) {
        actions.startBooster(sender.bukkit(), multiplier, minutes);
    }

    @FromConfig(value = "boost-stop", fallbackName = "boost stop", description = "Stop the boost a command started")
    @Permission("uxmjobs.admin.boost")
    public void stopBoost(Sender sender) {
        actions.stopBooster(sender.bukkit());
    }

    @FromConfig(
            value = "preview",
            fallbackName = "preview",
            description = "Print what a job pays at levels 1, 10, 50 and 100, before anybody plays")
    @Permission("uxmjobs.admin.preview")
    public void preview(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        actions.preview(sender.bukkit(), job);
    }

    @FromConfig(
            value = "report",
            fallbackName = "report",
            description = "How much money this plugin created in the window, and from what")
    @Permission("uxmjobs.admin.report")
    public void report(Sender sender) {
        report.refresh();
        actions.report(sender.bukkit(), settings.current().report().windowMillis());
    }

    @FromConfig(
            value = "report-menu",
            fallbackName = "report menu",
            description = "The same report as a window, which is the shape the brief names")
    @Permission("uxmjobs.admin.report")
    @PlayerOnly
    public void reportMenu(Sender sender) {
        reportWindow.openReport(player(sender));
    }

    @FromConfig(
            value = "alerts",
            fallbackName = "alerts",
            description = "The players whose income has left the distribution")
    @Permission("uxmjobs.admin.report")
    public void alerts(Sender sender) {
        PluginSettings.Report report = settings.current().report();
        actions.alerts(sender.bukkit(), report.windowMillis(), report.alertMultiple(), report.alertMinimumSample());
    }

    @FromConfig(value = "sign-update", fallbackName = "sign update", description = "Write every job sign again")
    @Permission(JobSignListener.PERMISSION)
    public void signUpdate(Sender sender) {
        signWall.redrawAllSoon(count ->
                messages.send(sender.bukkit(), Keys.SIGN_UPDATED, Text.placeholder("signs", String.valueOf(count))));
    }

    @FromConfig(value = "prune", fallbackName = "prune", description = "Drop every row past its retention window now")
    @Permission("uxmjobs.admin.prune")
    public void prune(Sender sender) {
        PluginSettings.Retention retention = settings.current().retention();
        actions.prune(sender.bukkit(), retention.ledgerMillis(), retention.decayMillis(), retention.payoutMillis());
    }

    @FromConfig(
            value = "inspect",
            fallbackName = "inspect",
            description = "What the operator is looking at, in the words a price table wants")
    @Permission("uxmjobs.admin.inspect")
    @PlayerOnly
    public void inspect(Sender sender) {
        actions.inspect(player(sender));
    }

    @FromConfig(
            value = "zone-wand",
            fallbackName = "zone wand",
            description = "Put the zone wand in the operator's hand")
    @Permission(ZoneWandListener.PERMISSION)
    @PlayerOnly
    public void zoneWand(Sender sender) {
        zones.giveWand(player(sender));
    }

    @FromConfig(
            value = "zone-define",
            fallbackName = "zone define",
            description = "Turn what the wand marked into a zone, written to its own file")
    @Permission(ZoneWandListener.PERMISSION)
    @PlayerOnly
    public void zoneDefine(Sender sender, @Arg("zone") String zone) {
        zones.define(player(sender), zone);
    }

    @FromConfig(
            value = "zone-name",
            fallbackName = "zone name",
            description = "Define a zone whose name the operator types into a screen")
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
            description = "Take a zone away, and with it every block it still owed the world")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneDelete(Sender sender, @Arg("zone") String zone) {
        zones.delete(sender.bukkit(), zone);
    }

    @FromConfig(
            value = "zone-list",
            fallbackName = "zone list",
            description = "Every zone this server has, with its size and what money is worth inside it")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneList(Sender sender) {
        zones.list(sender.bukkit());
    }

    @FromConfig(
            value = "zone-requirement",
            fallbackName = "zone requirement",
            description = "Add one line to what a zone asks of a player before it pays the bonus")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRequirement(
            Sender sender, @Arg("zone") String zone, @Arg(value = "requirement", greedy = true) String requirement) {
        zones.addRequirement(sender.bukkit(), zone, requirement);
    }

    @FromConfig(
            value = "zone-requirements-clear",
            fallbackName = "zone requirements clear",
            description = "Take every requirement off a zone")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRequirementsClear(Sender sender, @Arg("zone") String zone) {
        zones.clearRequirements(sender.bukkit(), zone);
    }

    @FromConfig(
            value = "zone-regenerate",
            fallbackName = "zone regenerate",
            description = "Put the blocks that are due back now")
    @Permission(ZoneWandListener.PERMISSION)
    public void zoneRegenerate(Sender sender) {
        zones.regenerate(sender.bukkit());
    }

    @FromConfig(
            value = "lang",
            fallbackName = "lang",
            description = "Say what language this player reads, and what else this server has")
    @PlayerOnly
    public void language(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.LANGUAGE_CURRENT,
                Text.placeholder("language", LanguageNames.of(messages.localeOf(player))));
        messages.send(player, Keys.LANGUAGE_CHOICES, Text.component("languages", available(player)));
    }

    @FromConfig(
            value = "lang-set",
            fallbackName = "lang set",
            description = "Read this plugin in one language, whatever the client is set to")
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

    @FromConfig(
            value = "lang-reset",
            fallbackName = "lang reset",
            description = "Follow the client again, as a player who never chose anything does")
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
            description = "Set the language another player reads")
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
            description = "Clear the language another player chose")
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
