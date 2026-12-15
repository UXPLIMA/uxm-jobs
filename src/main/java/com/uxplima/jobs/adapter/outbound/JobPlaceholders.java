package com.uxplima.jobs.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.OfflinePlayer;

import com.uxplima.jobs.application.JoinJob;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.IncomeWindows;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.PlayerNodes;
import com.uxplima.jobs.application.port.ZoneMultipliers;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.Rules;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.jobs.domain.Titles;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderProvider;
import org.jspecify.annotations.Nullable;

public final class JobPlaceholders implements PlaceholderProvider {

    public static final String IDENTIFIER = "uxmjobs";

    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final LiveBoosters boosters;
    private final IncomeWindows windows;
    private final ContractRepository contracts;
    private final PlayerNodes nodes;
    private final JoinJob joining;
    private final Clock clock;
    private final java.util.function.Supplier<Titles> titles;
    private final java.util.function.Supplier<Rules> rules;
    private final ZoneMultipliers zones;
    private final BoardPlaceholders boards;

    public JobPlaceholders(
            JobCatalogue catalogue,
            EmploymentRepository repository,
            LiveBoosters boosters,
            IncomeWindows windows,
            ContractRepository contracts,
            PlayerNodes nodes,
            JoinJob joining,
            Clock clock,
            java.util.function.Supplier<Titles> titles,
            java.util.function.Supplier<Rules> rules,
            ZoneMultipliers zones,
            BoardPlaceholders boards) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.boosters = Objects.requireNonNull(boosters, "boosters");
        this.windows = Objects.requireNonNull(windows, "windows");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.joining = Objects.requireNonNull(joining, "joining");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.titles = Objects.requireNonNull(titles, "titles");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.zones = Objects.requireNonNull(zones, "zones");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    @Override
    public @Nullable String onRequest(@Nullable OfflinePlayer player, String params) {
        Objects.requireNonNull(params, "params");
        String request = params.toLowerCase(Locale.ROOT);
        @Nullable String board = boards.answer(player, request);
        if (board != null || boards.isBoardKey(request)) {
            return board;
        }
        String[] parts = request.split("_", -1);
        if (parts.length == 0) {
            return null;
        }
        String answer = answerFor(player, request, parts);
        return answer;
    }

    private @Nullable String answerFor(@Nullable OfflinePlayer player, String request, String[] parts) {
        if (player == null) {
            return null;
        }
        UUID id = player.getUniqueId();
        PlayerJobs held = repository.of(id);
        return switch (parts[0]) {
            case "slots" -> slotsOf(parts, id, held);
            case "points" -> PaymentFeedback.format(held.points());
            case "prefix" -> prefixOf(held);
            case "booster" -> boosterOf(parts, id);
            case "cap" -> capOf(parts, id);
            case "earned" -> earnedOf(parts, id);
            case "zone" -> zoneOf(player);
            case "contract" -> contractOf(parts, id);
            case "promotion" -> promotionOf(parts, id);
            default -> perJob(request, id, held);
        };
    }

    private String zoneOf(OfflinePlayer player) {
        if (!(player instanceof org.bukkit.entity.Player online)) {
            return "";
        }
        org.bukkit.entity.Entity standing = online;
        org.bukkit.Location where = standing.getLocation();
        BlockRef block =
                new BlockRef(online.getWorld().getName(), where.getBlockX(), where.getBlockY(), where.getBlockZ());
        return zones.nameAt(online.getUniqueId(), block).orElse("");
    }

    private static final List<String> JOB_FACTS =
            List.of("seats_left", "can_join", "xp_next", "level", "xp", "progress", "title", "joined", "workers");

    private @Nullable String perJob(String request, UUID player, PlayerJobs held) {
        for (String fact : JOB_FACTS) {
            if (!request.startsWith(fact + "_")) {
                continue;
            }
            Optional<Job> job = jobNamed(request.substring(fact.length() + 1));
            if (job.isPresent()) {
                return factOf(fact, job.get(), player, held);
            }
        }
        return null;
    }

    private String factOf(String fact, Job job, UUID player, PlayerJobs held) {
        Optional<Employment> employment = held.in(job.id());
        double experience = employment.map(Employment::experience).orElse(0.0);
        return switch (fact) {
            case "level" ->
                String.valueOf(employment.map(row -> row.levelOn(job.curve())).orElse(0));
            case "xp" -> PaymentFeedback.format(experience);
            case "xp_next" -> PaymentFeedback.format(job.curve().remainingAt(experience));
            case "progress" -> PaymentFeedback.format(job.curve().progressAt(experience) * 100);
            case "joined" -> String.valueOf(held.holds(job.id()));
            case "workers" -> String.valueOf(repository.seatsTaken().getOrDefault(job.id(), 0));
            case "seats_left" -> seatsLeftOf(job);
            case "can_join" -> String.valueOf(joining.couldJoin(player, job));
            case "title" -> titleOf(job, employment);
            default -> "";
        };
    }

    private String titleOf(Job job, Optional<Employment> employment) {
        int level = employment.map(row -> row.levelOn(job.curve())).orElse(0);
        return titles.get().at(job.id(), level, "").orElse("");
    }

    private String seatsLeftOf(Job job) {
        if (!job.hasSeatLimit()) {
            return "";
        }
        return String.valueOf(Math.max(0, job.seats() - repository.seatsTaken().getOrDefault(job.id(), 0)));
    }

    private String slotsOf(String[] parts, UUID player, PlayerJobs held) {
        if (parts.length < 2 || !parts[1].equals("max")) {
            return String.valueOf(held.held());
        }
        return String.valueOf(rules.get()
                .slots()
                .limitFor(nodes.numbersUnder(player, rules.get().slots().nodes().prefix())));
    }

    private String contractOf(String[] parts, UUID player) {
        Optional<SignedContract> live = liveContractOf(player);
        if (parts.length >= 2 && parts[1].equals("points")) {
            return PaymentFeedback.format(live.map(SignedContract::points).orElse(0.0));
        }
        return live.map(SignedContract::contractId).orElse("");
    }

    private String promotionOf(String[] parts, UUID player) {
        if (parts.length < 2 || !parts[1].equals("left")) {
            return "";
        }
        return liveContractOf(player)
                .filter(signed -> signed.promotionGoal() > 0 && !signed.promotionSettled())
                .map(signed -> PaymentFeedback.format(Math.max(0, signed.promotionGoal() - signed.points())))
                .orElse("");
    }

    private Optional<SignedContract> liveContractOf(UUID player) {
        long now = clock.millis();
        return contracts.of(player).values().stream()
                .filter(signed -> signed.isLive(now))
                .min(java.util.Comparator.comparingLong(SignedContract::expiresAtMillis));
    }

    private String prefixOf(PlayerJobs held) {
        List<String> names =
                held.employments().keySet().stream().map(JobId::value).toList();
        return String.join(" ", names);
    }

    private String boosterOf(String[] parts, UUID player) {
        if (parts.length < 2) {
            return "1.00";
        }
        Currency currency = Currency.byId(parts[1]).orElse(Currency.MONEY);
        List<Double> multipliers = boosters.everyLiveBooster(player, clock.millis()).stream()
                .filter(booster ->
                        booster.currencies().isEmpty() || booster.currencies().contains(currency))
                .map(booster -> booster.multiplier().evaluate(Variables.NONE))
                .toList();
        return PaymentFeedback.format(rules.get().boosters().combine(multipliers));
    }

    private String capOf(String[] parts, UUID player) {
        if (parts.length >= 2 && parts[1].equals("reset")) {
            return String.valueOf(Math.max(0, (windows.resetsAt(player) - clock.millis()) / 60_000));
        }
        if (parts.length < 3) {
            return "";
        }
        Currency currency = Currency.byId(parts[2]).orElse(Currency.MONEY);
        double remaining = rules.get().capOf(currency).remaining(windows.earned(player, currency));
        return Double.isInfinite(remaining) ? "" : PaymentFeedback.format(remaining);
    }

    private String earnedOf(String[] parts, UUID player) {
        Currency currency =
                parts.length < 2 ? Currency.MONEY : Currency.byId(parts[1]).orElse(Currency.MONEY);
        return PaymentFeedback.format(windows.earned(player, currency));
    }

    private Optional<Job> jobNamed(String wanted) {
        try {
            return catalogue.byId(JobId.of(wanted));
        } catch (IllegalArgumentException notAJobName) {
            return Optional.empty();
        }
    }
}
