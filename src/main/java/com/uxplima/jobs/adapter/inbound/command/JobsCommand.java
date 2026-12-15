package com.uxplima.jobs.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.inbound.gui.JobDialogs;
import com.uxplima.jobs.adapter.inbound.gui.JobMenus;
import com.uxplima.jobs.adapter.inbound.listener.LastPayments;
import com.uxplima.jobs.adapter.outbound.LiveBoosters;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.application.BuyFromShop;
import com.uxplima.jobs.application.JobBoards;
import com.uxplima.jobs.application.JoinJob;
import com.uxplima.jobs.application.LeaveJob;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.Payment;
import com.uxplima.jobs.domain.Payslip;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.ShopEntry;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.PlayerOnly;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = JobsCommand.KEY, fallbackName = "jobs", description = "The jobs you work and what they pay")
public final class JobsCommand {

    public static final String KEY = "jobs";

    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final JobDialogs dialogs;
    private final JoinJob joinJob;
    private final LeaveJob leaveJob;
    private final Messages messages;
    private final PaymentFeedback feedback;
    private final LastPayments lastPayments;
    private final LiveBoosters boosters;
    private final Leaderboards leaderboards;
    private final com.uxplima.uxmlib.board.Leaderboard periods;
    private final java.util.function.IntSupplier chatLines;
    private final Clock clock;
    private final JobMenus menus;
    private final BuyFromShop shop;

    public JobsCommand(
            JobCatalogue catalogue,
            EmploymentRepository repository,
            JoinJob joinJob,
            LeaveJob leaveJob,
            JobDialogs dialogs,
            Messages messages,
            PaymentFeedback feedback,
            LastPayments lastPayments,
            LiveBoosters boosters,
            Leaderboards leaderboards,
            com.uxplima.uxmlib.board.Leaderboard periods,
            java.util.function.IntSupplier chatLines,
            Clock clock,
            JobMenus menus,
            BuyFromShop shop) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.dialogs = Objects.requireNonNull(dialogs, "dialogs");
        this.joinJob = Objects.requireNonNull(joinJob, "joinJob");
        this.leaveJob = Objects.requireNonNull(leaveJob, "leaveJob");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.lastPayments = Objects.requireNonNull(lastPayments, "lastPayments");
        this.boosters = Objects.requireNonNull(boosters, "boosters");
        this.leaderboards = Objects.requireNonNull(leaderboards, "leaderboards");
        this.periods = Objects.requireNonNull(periods, "periods");
        this.chatLines = Objects.requireNonNull(chatLines, "chatLines");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.menus = Objects.requireNonNull(menus, "menus");
        this.shop = Objects.requireNonNull(shop, "shop");
    }

    @Subcommand("")
    @PlayerOnly
    public void board(Sender sender) {
        menus.openBoard(player(sender));
    }

    @FromConfig(value = "mine", fallbackName = "mine", description = "The jobs this player works, written out")
    @PlayerOnly
    public void mine(Sender sender) {
        Player player = player(sender);
        PlayerJobs held = repository.of(player.getUniqueId());
        if (held.employments().isEmpty()) {
            messages.send(player, Keys.JOB_LIST_EMPTY);
            return;
        }
        messages.send(player, Keys.JOB_LIST_HEADER);
        for (Employment employment : held.employments().values()) {
            catalogue
                    .byId(employment.job())
                    .ifPresent(job -> messages.send(
                            player,
                            Keys.JOB_LIST_LINE,
                            Text.placeholder("job", job.nameIn(languageOf(player))),
                            Text.placeholder("level_number", String.valueOf(employment.levelOn(job.curve()))),
                            Text.placeholder(
                                    "progress",
                                    PaymentFeedback.format(job.curve().progressAt(employment.experience()) * 100))));
        }
    }

    @FromConfig(
            value = "browse",
            fallbackName = "browse",
            description = "Every job the server has, with what it is for")
    @PlayerOnly
    public void browse(Sender sender) {
        Player player = player(sender);
        messages.send(player, Keys.JOB_LIST_HEADER);
        for (Job job : catalogue.all()) {
            messages.send(
                    player,
                    Keys.JOB_BROWSE_LINE,
                    Text.placeholder("job", job.nameIn(languageOf(player))),
                    Text.placeholder("description", job.descriptionIn(languageOf(player))));
        }
    }

    @FromConfig(value = "join", fallbackName = "join", description = "Sign on to a job")
    @PlayerOnly
    public void join(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        Player player = player(sender);
        Optional<Job> found = jobNamed(job);
        double fee = found.map(one -> one.joinCost().evaluate(Variables.NONE)).orElse(0.0);
        if (found.isEmpty() || fee <= 0 || !dialogs.available()) {
            report(player, joinJob.join(player.getUniqueId(), job));
            return;
        }
        dialogs.confirmJoin(
                player,
                found.get().nameIn(languageOf(player)),
                PaymentFeedback.format(fee),
                () -> report(player, joinJob.join(player.getUniqueId(), job)));
    }

    @FromConfig(value = "leave", fallbackName = "leave", description = "Walk away from a job, and pay for walking away")
    @PlayerOnly
    public void leave(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        Player player = player(sender);
        Optional<Job> found = jobNamed(job);
        Optional<Double> cost = found.flatMap(one -> leaveJob.costFor(player.getUniqueId(), one.id()));
        if (found.isEmpty() || cost.isEmpty() || !dialogs.available() || !dialogs.confirmsLeaving()) {
            report(player, leaveJob.leave(player.getUniqueId(), job));
            return;
        }
        double experience = repository
                .of(player.getUniqueId())
                .in(found.get().id())
                .map(Employment::experience)
                .orElse(0.0);
        dialogs.confirmLeave(
                player,
                found.get().nameIn(languageOf(player)),
                PaymentFeedback.format(cost.get()),
                PaymentFeedback.format(experience),
                () -> report(player, leaveJob.leave(player.getUniqueId(), job)));
    }

    @FromConfig(value = "quit", fallbackName = "quit", description = "What leaving would cost, before it is paid")
    @PlayerOnly
    public void quit(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        Player player = player(sender);
        Optional<Job> found = jobNamed(job);
        if (found.isEmpty()) {
            messages.send(player, Keys.JOB_UNKNOWN, Text.placeholder("input", job));
            return;
        }
        Optional<Double> cost =
                leaveJob.costFor(player.getUniqueId(), found.get().id());
        if (cost.isEmpty()) {
            messages.send(
                    player,
                    Keys.JOB_NOT_HELD,
                    Text.placeholder("job", found.get().nameIn(languageOf(player))));
            return;
        }
        double experience = repository
                .of(player.getUniqueId())
                .in(found.get().id())
                .map(Employment::experience)
                .orElse(0.0);
        messages.send(
                player,
                Keys.JOB_LEAVE_CONFIRM,
                Text.placeholder("job", found.get().nameIn(languageOf(player))),
                Text.placeholder("cost", PaymentFeedback.format(cost.get())),
                Text.placeholder("experience", PaymentFeedback.format(experience)));
    }

    @FromConfig(
            value = "stats",
            fallbackName = "stats",
            description = "One job's level, experience and what is left to the next")
    @PlayerOnly
    public void stats(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        Player player = player(sender);
        Optional<Job> found = jobNamed(job);
        if (found.isEmpty()) {
            messages.send(player, Keys.JOB_UNKNOWN, Text.placeholder("input", job));
            return;
        }
        Optional<Employment> held =
                repository.of(player.getUniqueId()).in(found.get().id());
        if (held.isEmpty()) {
            messages.send(
                    player,
                    Keys.JOB_NOT_HELD,
                    Text.placeholder("job", found.get().nameIn(languageOf(player))));
            return;
        }
        Job theJob = found.get();
        Employment employment = held.get();
        messages.send(
                player,
                Keys.JOB_STATS,
                Text.placeholder("job", theJob.nameIn(languageOf(player))),
                Text.placeholder("level_number", String.valueOf(employment.levelOn(theJob.curve()))),
                Text.placeholder("experience", PaymentFeedback.format(employment.experience())),
                Text.placeholder(
                        "remaining", PaymentFeedback.format(theJob.curve().remainingAt(employment.experience()))));
    }

    @FromConfig(
            value = "points",
            fallbackName = "points",
            description = "The points balance, which only the job shop spends")
    @PlayerOnly
    public void points(Sender sender) {
        Player player = player(sender);
        messages.send(
                player,
                Keys.JOB_POINTS,
                Text.placeholder(
                        "points",
                        PaymentFeedback.format(
                                repository.of(player.getUniqueId()).points())));
    }

    @FromConfig(value = "top", fallbackName = "top", description = "The leaderboard")
    public void top(
            Sender sender,
            @Arg(value = "job", optional = true, def = "") @SuggestUsing(BoardSuggestions.BOARD) String job,
            @Arg(value = "period", optional = true, def = "alltime") @SuggestUsing(BoardSuggestions.PERIOD)
                    String period) {
        CommandSender who = sender.bukkit();
        Optional<BoardPeriod> when = BoardPeriod.byWord(period.toLowerCase(Locale.ROOT));
        Optional<Job> named = jobNamed(job);
        boolean total = job.isBlank() || job.equalsIgnoreCase(JobBoards.TOTAL);
        if (when.isEmpty() || (named.isEmpty() && !total)) {
            messages.send(who, Keys.TOP_UNKNOWN, Text.placeholder("board", job), Text.placeholder("period", period));
            return;
        }
        if (when.get() != BoardPeriod.ALLTIME) {
            printPeriod(who, named, when.get());
            return;
        }
        List<Leaderboards.Row> rows = job.isBlank()
                ? leaderboards.overall()
                : leaderboards.of(named.map(Job::id).orElse(null));
        if (rows.isEmpty()) {
            messages.send(who, leaderboards.ready() ? Keys.TOP_EMPTY : Keys.TOP_NOT_READY);
            return;
        }
        messages.send(who, Keys.TOP_HEADER, Text.placeholder("job", job.isBlank() ? "" : job));
        int rank = 1;
        for (Leaderboards.Row row : rows.subList(0, Math.min(rows.size(), chatLines.getAsInt()))) {
            messages.send(
                    who,
                    Keys.TOP_LINE,
                    Text.placeholder("rank_place", String.valueOf(rank++)),
                    Text.placeholder("player", row.name()),
                    Text.placeholder("level_number", String.valueOf(row.level())));
        }
    }

    private void printPeriod(CommandSender who, Optional<Job> job, BoardPeriod period) {
        Optional<com.uxplima.uxmlib.board.Board> board =
                periods.board(job.map(found -> found.id().value()).orElse(JobBoards.TOTAL));
        List<com.uxplima.uxmlib.board.Leaderboard.Row> rows = IntStream.rangeClosed(1, chatLines.getAsInt())
                .mapToObj(place -> board.flatMap(found -> periods.at(found, period, place)))
                .flatMap(Optional::stream)
                .toList();
        messages.send(
                who,
                Keys.TOP_PERIOD_HEADER,
                Text.component(
                        "board",
                        job.<net.kyori.adventure.text.Component>map(found -> net.kyori.adventure.text.Component.text(
                                        found.id().value()))
                                .orElseGet(() -> messages.render(who, Keys.BOARD_TOTAL))),
                Text.component("period", messages.render(who, periodName(period))));
        if (rows.isEmpty()) {
            messages.send(who, Keys.TOP_EMPTY);
            return;
        }
        for (int place = 0; place < rows.size(); place++) {
            com.uxplima.uxmlib.board.Leaderboard.Row row = rows.get(place);
            String score = job.isPresent()
                    ? PaymentFeedback.format(row.score() / (double) JobBoards.HUNDREDTHS)
                    : String.valueOf(row.score());
            messages.send(
                    who,
                    Keys.TOP_PERIOD_LINE,
                    Text.placeholder("rank_place", String.valueOf(place + 1)),
                    Text.placeholder("player", row.name()),
                    Text.placeholder("score", score));
        }
    }

    private static Keys periodName(BoardPeriod period) {
        return switch (period) {
            case ALLTIME -> Keys.PERIOD_ALLTIME;
            case MONTHLY -> Keys.PERIOD_MONTHLY;
            case WEEKLY -> Keys.PERIOD_WEEKLY;
            case DAILY -> Keys.PERIOD_DAILY;
        };
    }

    @FromConfig(value = "why", fallbackName = "why", description = "Why the last piece of work paid what it paid")
    @PlayerOnly
    public void why(Sender sender) {
        Player player = player(sender);
        Optional<Payslip> slip = lastPayments.of(player.getUniqueId());
        if (slip.isEmpty()) {
            messages.send(player, Keys.WHY_NOTHING);
            return;
        }
        for (Payment payment : slip.get().payments()) {
            explain(player, payment);
        }
    }

    @FromConfig(value = "boosters", fallbackName = "boosters", description = "What is boosting this player right now")
    @PlayerOnly
    public void boosters(Sender sender) {
        Player player = player(sender);
        List<Booster> live = boosters.everyLiveBooster(player.getUniqueId(), clock.millis());
        if (live.isEmpty()) {
            messages.send(player, Keys.BOOSTER_NONE);
            return;
        }
        for (Booster booster : live) {
            messages.send(
                    player,
                    Keys.BOOSTER_LINE,
                    Text.placeholder(
                            "multiplier",
                            PaymentFeedback.format(
                                    booster.multiplier().evaluate(com.uxplima.jobs.domain.Variables.NONE))),
                    Text.placeholder("kind", kindOf(booster)),
                    Text.placeholder("detail", detailOf(booster)));
        }
    }

    @FromConfig(
            value = "toggle",
            fallbackName = "toggle",
            description = "Turn the payment line on the action bar on or off")
    @PlayerOnly
    public void toggle(Sender sender) {
        Player player = player(sender);
        boolean on = feedback.toggleActionBar(player.getUniqueId());
        messages.send(player, on ? Keys.PAY_TOGGLED_ON : Keys.PAY_TOGGLED_OFF);
    }

    @FromConfig(value = "bar", fallbackName = "bar", description = "Turn the progress bar on or off")
    @PlayerOnly
    public void bar(Sender sender) {
        Player player = player(sender);
        boolean on = feedback.toggleBossBar(player.getUniqueId());
        messages.send(player, on ? Keys.BOSS_BAR_TOGGLED_ON : Keys.BOSS_BAR_TOGGLED_OFF);
    }

    @FromConfig(
            value = "menu",
            fallbackName = "menu",
            description = "One job's window: what it pays, the level, and the way out of it")
    @PlayerOnly
    public void menu(Sender sender, @Arg("job") @SuggestUsing(JobSuggestions.KEY) String job) {
        Player player = player(sender);
        Optional<Job> found = jobNamed(job);
        if (found.isEmpty()) {
            messages.send(player, Keys.JOB_UNKNOWN, Text.placeholder("input", job));
            return;
        }
        menus.openJob(player, found.get().id());
    }

    @FromConfig(
            value = "board",
            fallbackName = "board",
            description = "The leaderboard as a window rather than as lines")
    @PlayerOnly
    public void topWindow(Sender sender) {
        menus.openTop(player(sender));
    }

    @FromConfig(value = "boosts", fallbackName = "boosts", description = "What is boosting this player, as a window")
    @PlayerOnly
    public void boostWindow(Sender sender) {
        menus.openBoosters(player(sender));
    }

    @FromConfig(
            value = "shop",
            fallbackName = "shop",
            description = "The job shop, which is the only place points are spent")
    @PlayerOnly
    public void shop(Sender sender) {
        Player player = player(sender);
        if (menus.canOpenShop()) {
            menus.openShop(player);
            return;
        }
        listTheShop(player);
    }

    private void listTheShop(Player player) {
        java.util.List<ShopEntry> reachable = shop.visibleTo(player.getUniqueId());
        if (reachable.isEmpty()) {
            messages.send(player, Keys.SHOP_EMPTY);
            return;
        }
        String language = languageOf(player);
        for (ShopEntry entry : reachable) {
            messages.send(
                    player,
                    Keys.SHOP_LINE,
                    Text.placeholder("entry", entry.nameIn(language)),
                    Text.placeholder("cost", PaymentFeedback.format(entry.cost())));
        }
    }

    @FromConfig(
            value = "buy",
            fallbackName = "buy",
            description = "Buy one line without opening the window, for a player who prefers to type")
    @PlayerOnly
    public void buy(Sender sender, @Arg("entry") String entry) {
        Player player = player(sender);
        switch (shop.buy(player.getUniqueId(), entry)) {
            case BuyFromShop.Outcome.Bought bought ->
                messages.send(
                        player,
                        Keys.SHOP_BOUGHT,
                        Text.placeholder("entry", bought.entry().nameIn(languageOf(player))),
                        Text.placeholder("cost", PaymentFeedback.format(bought.cost())),
                        Text.placeholder("points", PaymentFeedback.format(bought.left())));
            case BuyFromShop.Outcome.UnknownEntry unknown ->
                messages.send(player, Keys.SHOP_UNKNOWN_ENTRY, Text.placeholder("input", unknown.wanted()));
            case BuyFromShop.Outcome.NotReached locked ->
                messages.send(
                        player,
                        Keys.SHOP_NOT_REACHED,
                        Text.placeholder("entry", locked.entry().nameIn(languageOf(player))));
            case BuyFromShop.Outcome.NotEnoughPoints poor ->
                messages.send(
                        player,
                        Keys.SHOP_NOT_ENOUGH_POINTS,
                        Text.placeholder("entry", poor.entry().nameIn(languageOf(player))),
                        Text.placeholder("cost", PaymentFeedback.format(poor.cost())),
                        Text.placeholder("points", PaymentFeedback.format(poor.held())));
        }
    }

    @FromConfig(value = "archive", fallbackName = "archive", description = "What is kept of the jobs this player left")
    @PlayerOnly
    public void archive(Sender sender) {
        Player player = player(sender);
        PlayerJobs held = repository.of(player.getUniqueId());
        if (held.archives().isEmpty()) {
            messages.send(player, Keys.JOB_LIST_EMPTY);
            return;
        }
        messages.send(player, Keys.JOB_LIST_HEADER);
        held.archives()
                .values()
                .forEach(archive -> catalogue
                        .byId(archive.job())
                        .ifPresent(job -> messages.send(
                                player,
                                Keys.JOB_LIST_LINE,
                                Text.placeholder("job", job.nameIn(languageOf(player))),
                                Text.placeholder(
                                        "level_number",
                                        String.valueOf(job.curve().levelFor(archive.experience()))),
                                Text.placeholder("progress", "0"))));
    }

    private void explain(Player player, Payment payment) {
        messages.send(player, Keys.WHY_HEADER, Text.placeholder("action", payment.actionKey()));
        messages.send(
                player,
                Keys.WHY_LEDGER,
                Text.component("verdict", messages.render(player, JobsWords.of(payment.ledger()))));
        messages.send(
                player,
                Keys.WHY_GRADE,
                Text.component(
                        "reason",
                        messages.render(player, JobsWords.of(payment.grade().reason()))),
                Text.placeholder(
                        "multiplier", PaymentFeedback.format(payment.grade().multiplier())));
        line(player, JobsWords.Step.BASE, PaymentFeedback.format(payment.base()));
        line(player, JobsWords.Step.DECAY, PaymentFeedback.format(payment.decay()));
        line(player, JobsWords.Step.BOOSTER, PaymentFeedback.format(payment.booster()));
        line(player, JobsWords.Step.ZONE, PaymentFeedback.format(payment.zone()));
        line(player, JobsWords.Step.CLAIM, PaymentFeedback.format(payment.claim()));
        line(player, JobsWords.Step.BOUNDED, PaymentFeedback.format(payment.bounded()));
        line(player, JobsWords.Step.CAP, PaymentFeedback.format(payment.capFactor()));
        line(player, JobsWords.Step.TAX, PaymentFeedback.format(payment.tax()));
        messages.send(
                player,
                Keys.WHY_RESULT,
                Text.placeholder("amount", PaymentFeedback.format(payment.amount())),
                Text.placeholder("currency", payment.currency().id()));
    }

    private void line(Player player, JobsWords.Step step, String detail) {
        messages.send(
                player,
                Keys.WHY_LINE,
                Text.component("step", messages.render(player, JobsWords.of(step))),
                Text.placeholder("detail", detail));
    }

    private void report(Player player, JoinJob.Outcome outcome) {
        String language = languageOf(player);
        switch (outcome) {
            case JoinJob.Outcome.Joined joined ->
                messages.send(
                        player,
                        joined.restored() > 0 ? Keys.JOB_JOINED_RESTORED : Keys.JOB_JOINED,
                        Text.placeholder("job", joined.job().nameIn(language)),
                        Text.placeholder(
                                "level_number",
                                String.valueOf(
                                        joined.employment().levelOn(joined.job().curve()))),
                        Text.placeholder("experience", PaymentFeedback.format(joined.restored())));
            case JoinJob.Outcome.UnknownJob unknown ->
                messages.send(player, Keys.JOB_UNKNOWN, Text.placeholder("input", unknown.wanted()));
            case JoinJob.Outcome.AlreadyHeld already ->
                messages.send(
                        player,
                        Keys.JOB_ALREADY_HELD,
                        Text.placeholder("job", already.job().nameIn(language)));
            case JoinJob.Outcome.NoSlot full ->
                messages.send(player, Keys.JOB_NO_SLOT, Text.placeholder("limit", String.valueOf(full.limit())));
            case JoinJob.Outcome.NoSeats taken ->
                messages.send(
                        player,
                        Keys.JOB_NO_SEATS,
                        Text.placeholder("job", taken.job().nameIn(language)),
                        Text.placeholder("seats", String.valueOf(taken.seats())));
            case JoinJob.Outcome.CoolingDown waiting ->
                messages.send(
                        player,
                        Keys.JOB_COOLING_DOWN,
                        Text.placeholder("job", waiting.job().nameIn(language)),
                        Text.placeholder("time", minutes(waiting.millisLeft())));
            case JoinJob.Outcome.NotQualified refused ->
                messages.send(
                        player,
                        Keys.JOB_NOT_QUALIFIED,
                        Text.placeholder("job", refused.job().nameIn(language)));
            case JoinJob.Outcome.CannotAffordFee poor ->
                messages.send(
                        player,
                        Keys.JOB_JOIN_FEE_UNPAID,
                        Text.placeholder("job", poor.job().nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(poor.fee())));
        }
    }

    private void report(Player player, LeaveJob.Outcome outcome) {
        String language = languageOf(player);
        switch (outcome) {
            case LeaveJob.Outcome.Left left ->
                messages.send(
                        player,
                        Keys.JOB_LEFT,
                        Text.placeholder("job", left.job().nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(left.cost())),
                        Text.placeholder("experience", PaymentFeedback.format(left.archivedExperience())));
            case LeaveJob.Outcome.UnknownJob unknown ->
                messages.send(player, Keys.JOB_UNKNOWN, Text.placeholder("input", unknown.wanted()));
            case LeaveJob.Outcome.NotHeld notHeld ->
                messages.send(
                        player,
                        Keys.JOB_NOT_HELD,
                        Text.placeholder("job", notHeld.job().nameIn(language)));
            case LeaveJob.Outcome.CannotAfford poor ->
                messages.send(
                        player,
                        Keys.JOB_LEAVE_UNPAID,
                        Text.placeholder("job", poor.job().nameIn(language)),
                        Text.placeholder("cost", PaymentFeedback.format(poor.cost())));
        }
    }

    private static String kindOf(Booster booster) {
        return switch (booster) {
            case Booster.ByPermission ignored -> "permission";
            case Booster.Timed ignored -> "timed";
            case Booster.Scheduled ignored -> "scheduled";
        };
    }

    private static String detailOf(Booster booster) {
        return switch (booster) {
            case Booster.ByPermission node -> node.node();
            case Booster.Timed timed -> timed.id();
            case Booster.Scheduled scheduled -> scheduled.id();
        };
    }

    private static String minutes(long millis) {
        return String.valueOf(Math.max(1, millis / 60_000));
    }

    private Optional<Job> jobNamed(String wanted) {
        try {
            return catalogue.byId(JobId.of(wanted));
        } catch (IllegalArgumentException notAJobName) {
            return Optional.empty();
        }
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }

    private Player player(Sender sender) {
        if (sender.bukkit() instanceof Player player) {
            return player;
        }
        throw new IllegalStateException(
                "a player-only command reached a " + sender.bukkit().getClass());
    }
}
