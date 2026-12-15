package com.uxplima.jobs.adapter.inbound.listener;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.PlaceholderRise;
import com.uxplima.jobs.domain.PricedAction;
import com.uxplima.jobs.domain.WorkEvent;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;

public final class PlaceholderActions implements Listener {

    private final Server server;
    private final Scheduler scheduler;
    private final WorkReporter reporter;
    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final Clock clock;
    private final BiFunction<Player, String, String> read;
    private final Supplier<PluginSettings.PlaceholderSource> settings;

    private final Map<UUID, Map<String, Double>> lastValue = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastRead = new ConcurrentHashMap<>();

    public PlaceholderActions(
            Server server,
            Scheduler scheduler,
            WorkReporter reporter,
            JobCatalogue catalogue,
            EmploymentRepository repository,
            Clock clock,
            BiFunction<Player, String, String> read,
            Supplier<PluginSettings.PlaceholderSource> settings) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.read = Objects.requireNonNull(read, "read");
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public TaskHandle start() {
        Duration period = Duration.ofMillis(Math.max(1000, settings.get().minimumMillis()));
        return scheduler.globalTimer(period, period, handle -> readEveryone());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer().getUniqueId());
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastValue.remove(player);
        lastRead.remove(player);
    }

    private void readEveryone() {
        for (Player player : server.getOnlinePlayers()) {
            if (dueFor(player.getUniqueId())) {
                scheduler.entity(player, () -> readFor(player));
            }
        }
    }

    private boolean dueFor(UUID player) {
        long now = clock.millis();
        Long before = lastRead.get(player);
        if (before != null && now - before < settings.get().minimumMillis()) {
            return false;
        }
        lastRead.put(player, now);
        return true;
    }

    private void readFor(Player player) {
        UUID id = player.getUniqueId();
        for (Employment employment : repository.of(id).employments().values()) {
            Job job = catalogue.byId(employment.job()).orElse(null);
            if (job == null || !job.prices().prices(ActionType.PLACEHOLDER)) {
                continue;
            }
            for (PricedAction action : job.prices().of(ActionType.PLACEHOLDER)) {
                readOne(player, action.target());
            }
        }
    }

    private void readOne(Player player, String template) {
        OptionalDouble answer = numberOf(player, template);
        if (answer.isEmpty()) {
            return;
        }
        double now = answer.getAsDouble();
        UUID id = player.getUniqueId();
        Map<String, Double> mine = lastValue.computeIfAbsent(id, key -> new ConcurrentHashMap<>());
        Double before = mine.put(template, now);
        OptionalDouble work = PlaceholderRise.between(
                before == null ? OptionalDouble.empty() : OptionalDouble.of(before),
                now,
                settings.get().maximumStep());
        if (work.isEmpty()) {
            return;
        }
        double step = work.getAsDouble();
        reporter.report(
                player,
                WorkEvent.ofAmount(id, ActionType.PLACEHOLDER, template, step, WorkReporter.circumstance(player)));
    }

    private OptionalDouble numberOf(Player player, String template) {
        String answered = read.apply(player, template);
        if (answered.isBlank() || answered.equals(template)) {
            return OptionalDouble.empty();
        }
        try {
            double value = Double.parseDouble(answered.replace(",", "").strip());
            return Double.isFinite(value) ? OptionalDouble.of(value) : OptionalDouble.empty();
        } catch (NumberFormatException notANumber) {
            return OptionalDouble.empty();
        }
    }
}
