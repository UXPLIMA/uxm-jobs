package com.uxplima.jobs.adapter.inbound.command;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.outbound.LiveBoosters;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.BlockLedger;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.DecayCounters;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.PayoutLog;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Formula;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.PricedAction;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class AdminActions {

    private static final List<Integer> PREVIEW_LEVELS = List.of(1, 10, 50, 100);

    private final Server server;
    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final LiveBoosters boosters;
    private final BlockLedger ledger;
    private final DecayCounters counters;
    private final PayoutLog payouts;
    private final Messages messages;
    private final Clock clock;

    private final ContentTargets targets;

    public AdminActions(
            Server server,
            JobCatalogue catalogue,
            EmploymentRepository repository,
            LiveBoosters boosters,
            BlockLedger ledger,
            DecayCounters counters,
            PayoutLog payouts,
            Messages messages,
            Clock clock,
            ContentTargets targets) {
        this.server = Objects.requireNonNull(server, "server");
        this.targets = Objects.requireNonNull(targets, "targets");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.boosters = Objects.requireNonNull(boosters, "boosters");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.counters = Objects.requireNonNull(counters, "counters");
        this.payouts = Objects.requireNonNull(payouts, "payouts");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void giveExperience(CommandSender to, String playerName, String jobName, double amount) {
        withEmployment(to, playerName, jobName, (player, job, held) -> {
            Employment employment = held.in(job.id()).orElseGet(() -> Employment.fresh(job.id(), clock.millis()));
            repository.save(player.getUniqueId(), held.with(employment.plus(amount)));
            messages.send(
                    to,
                    Keys.ADMIN_EXPERIENCE_GIVEN,
                    Text.placeholder("player", player.getName()),
                    Text.placeholder("job", job.id().value()),
                    Text.placeholder("experience", PaymentFeedback.format(employment.experience() + amount)));
        });
    }

    public void setLevel(CommandSender to, String playerName, String jobName, int level) {
        withEmployment(to, playerName, jobName, (player, job, held) -> {
            Employment employment = held.in(job.id()).orElseGet(() -> Employment.fresh(job.id(), clock.millis()));
            double total = job.curve().totalFor(Math.max(1, level));
            repository.save(player.getUniqueId(), held.with(employment.at(total)));
            messages.send(
                    to,
                    Keys.ADMIN_LEVEL_SET,
                    Text.placeholder("player", player.getName()),
                    Text.placeholder("job", job.id().value()),
                    Text.placeholder("level_number", String.valueOf(Math.max(1, level))));
        });
    }

    public void givePoints(CommandSender to, String playerName, double amount) {
        Optional<Player> found = playerNamed(playerName);
        if (found.isEmpty()) {
            messages.send(to, Keys.ADMIN_UNKNOWN_PLAYER, Text.placeholder("input", playerName));
            return;
        }
        Player player = found.get();
        PlayerJobs held = repository.of(player.getUniqueId());
        PlayerJobs next = held.withPoints(held.points() + amount);
        repository.save(player.getUniqueId(), next);
        messages.send(
                to,
                Keys.ADMIN_POINTS_GIVEN,
                Text.placeholder("player", player.getName()),
                Text.placeholder("points", PaymentFeedback.format(next.points())));
    }

    public void startBooster(CommandSender to, double multiplier, int minutes) {
        boosters.start(
                "command",
                null,
                Formula.constant(multiplier),
                Set.of(),
                Set.of(),
                Duration.ofMinutes(Math.max(1, minutes)));
        messages.send(
                to,
                Keys.BOOSTER_STARTED,
                Text.placeholder("multiplier", PaymentFeedback.format(multiplier)),
                Text.placeholder("time", String.valueOf(Math.max(1, minutes))));
        messages.send(
                server,
                Keys.BOOSTER_BROADCAST,
                Text.placeholder("multiplier", PaymentFeedback.format(multiplier)),
                Text.placeholder("time", String.valueOf(Math.max(1, minutes))));
    }

    public void stopBooster(CommandSender to) {
        boosters.stop("command");
        messages.send(to, Keys.BOOSTER_STOPPED);
    }

    public void preview(CommandSender to, String jobName) {
        Optional<Job> found = jobNamed(jobName);
        if (found.isEmpty()) {
            messages.send(to, Keys.JOB_UNKNOWN, Text.placeholder("input", jobName));
            return;
        }
        Job job = found.get();
        messages.send(to, Keys.PREVIEW_HEADER, Text.placeholder("job", job.id().value()));
        for (PricedAction action : job.prices().all()) {
            for (Map.Entry<Currency, Formula> wage : action.wages().entrySet()) {
                previewOne(to, job, action, wage.getKey(), wage.getValue());
            }
        }
    }

    private void previewOne(CommandSender to, Job job, PricedAction action, Currency currency, Formula wage) {
        String[] amounts = new String[PREVIEW_LEVELS.size()];
        for (int index = 0; index < PREVIEW_LEVELS.size(); index++) {
            int level = PREVIEW_LEVELS.get(index);
            double raw = action.appliesAt(level)
                    ? wage.evaluate(
                            Variables.of(Map.of("level", (double) action.payLevel(level), "raw_level", (double) level)))
                    : 0;
            double bounded = job.boundsOf(currency).clamp(raw);
            amounts[index] = PaymentFeedback.format(bounded);
            if (job.boundsOf(currency).clamps(raw)) {
                messages.send(
                        to,
                        Keys.PREVIEW_CLAMPED,
                        Text.placeholder("action", action.key() + " " + currency.id()),
                        Text.placeholder("level_number", String.valueOf(level)));
            }
        }
        messages.send(
                to,
                Keys.PREVIEW_LINE,
                Text.placeholder("action", action.key() + " " + currency.id()),
                Text.placeholder("level1", amounts[0]),
                Text.placeholder("level10", amounts[1]),
                Text.placeholder("level50", amounts[2]),
                Text.placeholder("level100", amounts[3]));
    }

    public void report(CommandSender to, long windowMillis) {
        List<PayoutLog.Row> rows = payouts.since(clock.millis() - windowMillis);
        if (rows.isEmpty()) {
            messages.send(to, Keys.REPORT_EMPTY);
            return;
        }
        messages.send(to, Keys.REPORT_HEADER, Text.placeholder("window", String.valueOf(windowMillis / 60_000)));
        Map<String, Double> perJob = new java.util.TreeMap<>();
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (PayoutLog.Row row : rows) {
            perJob.merge(row.job() + " " + row.currency(), row.total(), Double::sum);
            counts.merge(row.job() + " " + row.currency(), row.payments(), Integer::sum);
        }
        perJob.forEach((job, total) -> messages.send(
                to,
                Keys.REPORT_LINE,
                Text.placeholder("job", job),
                Text.placeholder("amount", PaymentFeedback.format(total)),
                Text.placeholder("payments", String.valueOf(counts.getOrDefault(job, 0)))));
    }

    public void alerts(CommandSender to, long windowMillis, double multiple, int minimumSample) {
        List<PayoutLog.Row> rows = payouts.since(clock.millis() - windowMillis);
        Map<String, List<PayoutLog.Row>> byJob = new java.util.HashMap<>();
        for (PayoutLog.Row row : rows) {
            if (row.currency().equals(Currency.MONEY.id())) {
                byJob.computeIfAbsent(row.job(), key -> new java.util.ArrayList<>())
                        .add(row);
            }
        }
        byJob.forEach((job, jobRows) -> reportOutliers(to, job, jobRows, multiple, minimumSample));
    }

    private void reportOutliers(
            CommandSender to, String job, List<PayoutLog.Row> rows, double multiple, int minimumSample) {
        if (rows.size() < Math.max(1, minimumSample) || multiple <= 0) {
            return;
        }
        List<Double> totals = rows.stream().map(PayoutLog.Row::total).sorted().toList();
        double median = totals.get(totals.size() / 2);
        if (!(median > 0)) {
            return;
        }
        for (PayoutLog.Row row : rows) {
            if (row.total() >= median * multiple) {
                messages.send(
                        to,
                        Keys.ALERT_LINE,
                        Text.placeholder("player", nameOf(row.player())),
                        Text.placeholder("job", job),
                        Text.placeholder("amount", PaymentFeedback.format(row.total())),
                        Text.placeholder("multiple", PaymentFeedback.format(row.total() / median)));
            }
        }
    }

    public void prune(CommandSender to, long ledgerMillis, long decayMillis, long payoutMillis) {
        long now = clock.millis();
        int ledgerRows = ledgerMillis > 0 ? ledger.pruneBefore(now - ledgerMillis) : 0;
        int decayRows = decayMillis > 0 ? counters.pruneBefore(now - decayMillis) : 0;
        int payoutRows = payoutMillis > 0 ? payouts.pruneBefore(now - payoutMillis) : 0;
        messages.send(
                to,
                Keys.ADMIN_PRUNED,
                Text.placeholder("ledger", String.valueOf(ledgerRows)),
                Text.placeholder("decay", String.valueOf(decayRows)),
                Text.placeholder("payout", String.valueOf(payoutRows)));
    }

    public void inspect(Player player) {
        Entity target = player.getTargetEntity(8);
        if (target != null) {
            messages.send(player, Keys.ADMIN_INSPECT_ENTITY, Text.placeholder("id", targets.nameOf(target)));
            return;
        }
        org.bukkit.block.Block block = player.getTargetBlockExact(8);
        if (block != null && !block.getType().isAir()) {
            messages.send(player, Keys.ADMIN_INSPECT_BLOCK, Text.placeholder("id", targets.nameOf(block)));
            return;
        }
        org.bukkit.inventory.ItemStack held = player.getInventory().getItemInMainHand();
        if (!held.getType().isAir()) {
            messages.send(player, Keys.ADMIN_INSPECT_ITEM, Text.placeholder("id", targets.nameOf(held)));
            return;
        }
        messages.send(player, Keys.ADMIN_INSPECT_NOTHING);
    }

    @FunctionalInterface
    private interface WithEmployment {
        void run(Player player, Job job, PlayerJobs held);
    }

    private void withEmployment(CommandSender to, String playerName, String jobName, WithEmployment work) {
        Optional<Player> player = playerNamed(playerName);
        if (player.isEmpty()) {
            messages.send(to, Keys.ADMIN_UNKNOWN_PLAYER, Text.placeholder("input", playerName));
            return;
        }
        Optional<Job> job = jobNamed(jobName);
        if (job.isEmpty()) {
            messages.send(to, Keys.JOB_UNKNOWN, Text.placeholder("input", jobName));
            return;
        }
        work.run(player.get(), job.get(), repository.of(player.get().getUniqueId()));
    }

    private Optional<Player> playerNamed(String name) {
        return Optional.ofNullable(server.getPlayerExact(name));
    }

    private Optional<Job> jobNamed(String wanted) {
        try {
            return catalogue.byId(JobId.of(wanted));
        } catch (IllegalArgumentException notAJobName) {
            return Optional.empty();
        }
    }

    private String nameOf(UUID player) {
        Player online = server.getPlayer(player);
        return online == null ? player.toString() : online.getName();
    }
}
