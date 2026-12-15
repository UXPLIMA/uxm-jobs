package com.uxplima.jobs.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.inbound.command.Leaderboards;
import com.uxplima.jobs.adapter.outbound.LiveBoosters;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.application.BuyFromShop;
import com.uxplima.jobs.application.JoinJob;
import com.uxplima.jobs.application.LeaveJob;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.application.port.RewardClaims;
import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.LevelReward;
import com.uxplima.jobs.domain.PricedAction;
import com.uxplima.jobs.domain.ShopEntry;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class JobMenus {

    public static final String MENU_JOBS = "jobs";

    public static final String MENU_JOB = "job";
    public static final String MENU_LEVELS = "levels";
    public static final String MENU_QUIT = "quit";
    public static final String MENU_TOP = "top";
    public static final String MENU_BOOSTERS = "boosters";
    public static final String MENU_SHOP = "shop";

    private static final String SOURCE_JOBS = "jobs:all";
    private static final String SOURCE_ACTIONS = "jobs:actions";
    private static final String SOURCE_REWARDS = "jobs:rewards";
    private static final String SOURCE_TOP = "jobs:top";
    private static final String SOURCE_BOOSTERS = "jobs:boosters";
    private static final String SOURCE_SHOP = "jobs:shop";

    private static final String CONDITION_HELD = "jobs:held";
    private static final String CONDITION_CAN_JOIN = "jobs:can-join";

    private static final String ACTION_JOIN = "jobs:join";
    private static final String ACTION_LEAVE = "jobs:leave";
    private static final String ACTION_OPEN_JOB = "jobs:open-job";
    private static final String ACTION_OPEN_QUIT = "jobs:open-quit";
    private static final String ACTION_OPEN_LEVELS = "jobs:open-levels";
    private static final String ACTION_BUY = "jobs:buy";
    private static final String ACTION_CLAIM_REWARD = "jobs:claim-reward";

    private final Windows windows;
    private final Messages messages;
    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final JoinJob joinJob;
    private final LeaveJob leaveJob;
    private final Leaderboards leaderboards;
    private final LiveBoosters boosters;
    private final BuyFromShop shop;
    private final Clock clock;
    private final RewardClaims claims;
    private final RewardActions rewards;

    public JobMenus(
            MenuBindings bindings,
            Windows windows,
            Messages messages,
            JobCatalogue catalogue,
            EmploymentRepository repository,
            JoinJob joinJob,
            LeaveJob leaveJob,
            Leaderboards leaderboards,
            LiveBoosters boosters,
            BuyFromShop shop,
            Clock clock,
            RewardClaims claims,
            RewardActions rewards) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.joinJob = Objects.requireNonNull(joinJob, "joinJob");
        this.leaveJob = Objects.requireNonNull(leaveJob, "leaveJob");
        this.leaderboards = Objects.requireNonNull(leaderboards, "leaderboards");
        this.boosters = Objects.requireNonNull(boosters, "boosters");
        this.shop = Objects.requireNonNull(shop, "shop");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.claims = Objects.requireNonNull(claims, "claims");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(bindings, "bindings");

        bindings.list(SOURCE_JOBS, context -> List.copyOf(catalogue.all()));
        bindings.list(SOURCE_ACTIONS, this::pricedActions);
        bindings.list(SOURCE_REWARDS, this::levelRewards);
        bindings.list(SOURCE_TOP, this::topRows);
        bindings.list(SOURCE_BOOSTERS, this::liveBoosters);
        bindings.list(SOURCE_SHOP, context -> shop.visibleTo(context.viewer().getUniqueId()));

        bindings.condition(CONDITION_HELD, (context, args) -> holds(context));
        bindings.condition(CONDITION_CAN_JOIN, (context, args) -> !holds(context));

        bindings.action(ACTION_JOIN, this::join);
        bindings.action(ACTION_LEAVE, this::leave);
        bindings.action(ACTION_OPEN_JOB, context -> open(context, MENU_JOB));
        bindings.action(ACTION_OPEN_QUIT, context -> open(context, MENU_QUIT));
        bindings.action(ACTION_OPEN_LEVELS, context -> open(context, MENU_LEVELS));
        bindings.action(ACTION_BUY, this::buy);
        bindings.action(ACTION_CLAIM_REWARD, this::claimReward);

        registerFacts(bindings);
    }

    private void registerFacts(MenuBindings bindings) {
        theJobItself(bindings);
        theProgress(bindings);
        theSeatsAndTheState(bindings);
        theAction(bindings);
        theReward(bindings);
        theLeaderboardRow(bindings);
        theBooster(bindings);
        theShopLine(bindings);
        theViewer(bindings);
    }

    private void theJobItself(MenuBindings bindings) {
        bindings.placeholder(
                "job", context -> jobOf(context).map(job -> job.id().value()).orElse(""));
        bindings.placeholder(
                "job_name",
                context -> jobOf(context)
                        .map(job -> job.nameIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "job_description",
                context -> jobOf(context)
                        .map(job -> job.descriptionIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "job_icon", context -> jobOf(context).map(Job::icon).orElse("paper"));
    }

    private void theProgress(MenuBindings bindings) {
        bindings.placeholder("job_level", context -> String.valueOf(levelIn(context)));
        bindings.placeholder("job_experience", context -> PaymentFeedback.format(experienceIn(context)));
        bindings.placeholder(
                "job_progress",
                context -> jobOf(context)
                        .map(job -> PaymentFeedback.format(job.curve().progressAt(experienceIn(context)) * 100))
                        .orElse("0"));
        bindings.placeholder(
                "job_remaining",
                context -> jobOf(context)
                        .map(job -> PaymentFeedback.format(job.curve().remainingAt(experienceIn(context))))
                        .orElse("0"));
    }

    private void theSeatsAndTheState(MenuBindings bindings) {
        bindings.placeholder(
                "job_seats",
                context ->
                        jobOf(context).map(job -> String.valueOf(job.seats())).orElse("0"));
        bindings.placeholder("job_seats_left", this::seatsLeft);
        bindings.placeholder(
                "job_seats_state",
                context -> jobOf(context)
                        .map(job -> job.hasSeatLimit() ? "limited" : "unlimited")
                        .orElse("unlimited"));
        bindings.placeholder("job_held", context -> String.valueOf(holds(context)));
        bindings.placeholder("job_state", context -> holds(context) ? "held" : "free");
        bindings.placeholder("job_leave_cost", this::leaveCost);
        bindings.placeholder(
                "job_actions",
                context -> jobOf(context)
                        .map(job -> String.valueOf(job.prices().all().size()))
                        .orElse("0"));
    }

    private void theAction(MenuBindings bindings) {
        bindings.placeholder(
                "action_key",
                context -> entry(context, PricedAction.class)
                        .map(PricedAction::key)
                        .orElse(""));
        bindings.placeholder(
                "action_target",
                context -> entry(context, PricedAction.class)
                        .map(action -> readable(action.target()))
                        .orElse(""));
        bindings.placeholder(
                "action_type",
                context -> entry(context, PricedAction.class)
                        .map(action -> readable(action.type().id()))
                        .orElse(""));
        bindings.placeholder(
                "action_icon",
                context -> entry(context, PricedAction.class)
                        .map(PricedAction::target)
                        .orElse("paper"));
        bindings.placeholder("action_money", context -> wageOf(context, Currency.MONEY));
        bindings.placeholder("action_experience", context -> wageOf(context, Currency.EXPERIENCE));
        bindings.placeholder("action_points", context -> wageOf(context, Currency.POINTS));
    }

    private void theReward(MenuBindings bindings) {
        bindings.placeholder(
                "reward_level",
                context -> entry(context, LevelReward.class)
                        .map(reward -> String.valueOf(reward.level()))
                        .orElse("0"));
        bindings.placeholder(
                "reward_icon",
                context ->
                        entry(context, LevelReward.class).map(LevelReward::icon).orElse("paper"));
        bindings.placeholder("reward_state", this::rewardState);
    }

    private void theLeaderboardRow(MenuBindings bindings) {
        bindings.placeholder(
                "top_name",
                context -> entry(context, Leaderboards.Row.class)
                        .map(Leaderboards.Row::name)
                        .orElse(""));
        bindings.placeholder(
                "top_level",
                context -> entry(context, Leaderboards.Row.class)
                        .map(row -> String.valueOf(row.level()))
                        .orElse("0"));
    }

    private void theBooster(MenuBindings bindings) {
        bindings.placeholder(
                "booster_multiplier",
                context -> entry(context, Booster.class)
                        .map(booster ->
                                PaymentFeedback.format(booster.multiplier().evaluate(Variables.NONE)))
                        .orElse("1"));
        bindings.placeholder(
                "booster_kind",
                context -> entry(context, Booster.class).map(JobMenus::kindOf).orElse(""));
    }

    private void theShopLine(MenuBindings bindings) {
        bindings.placeholder(
                "shop_name",
                context -> entry(context, ShopEntry.class)
                        .map(line -> line.nameIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "shop_description",
                context -> entry(context, ShopEntry.class)
                        .map(line -> line.descriptionIn(languageOf(context.viewer())))
                        .orElse(""));
        bindings.placeholder(
                "shop_icon",
                context -> entry(context, ShopEntry.class).map(ShopEntry::icon).orElse("paper"));
        bindings.placeholder(
                "shop_cost",
                context -> entry(context, ShopEntry.class)
                        .map(line -> PaymentFeedback.format(line.cost()))
                        .orElse("0"));
        bindings.placeholder(
                "shop_affordable",
                context -> String.valueOf(entry(context, ShopEntry.class)
                        .map(line ->
                                repository.of(context.viewer().getUniqueId()).points() >= line.cost())
                        .orElse(false)));
    }

    private void theViewer(MenuBindings bindings) {
        bindings.placeholder(
                "player_points",
                context -> PaymentFeedback.format(
                        repository.of(context.viewer().getUniqueId()).points()));
        bindings.placeholder(
                "player_jobs",
                context -> String.valueOf(
                        repository.of(context.viewer().getUniqueId()).held()));
    }

    public void openBoard(Player player) {
        windows.open(player, MENU_JOBS, null);
    }

    public void openJob(Player player, JobId job) {
        windows.open(player, MENU_JOB, job);
    }

    public void openTop(Player player) {
        windows.open(player, MENU_TOP, null);
    }

    public void openShop(Player player) {
        windows.open(player, MENU_SHOP, null);
    }

    public boolean canOpenShop() {
        return windows.has(MENU_SHOP);
    }

    public void openBoosters(Player player) {
        windows.open(player, MENU_BOOSTERS, null);
    }

    public void openQuit(Player player, JobId job) {
        windows.open(player, MENU_QUIT, job);
    }

    private void open(MenuActionContext context, String window) {
        Player player = context.player();
        jobOf(context.context()).ifPresent(job -> windows.open(player, window, job.id()));
    }

    private void join(MenuActionContext context) {
        Player player = context.player();
        Optional<Job> job = jobOf(context.context());
        if (job.isEmpty()) {
            return;
        }
        player.closeInventory();
        JoinJob.Outcome outcome =
                joinJob.join(player.getUniqueId(), job.get().id().value());
        if (outcome instanceof JoinJob.Outcome.Joined joined) {
            messages.send(
                    player,
                    Keys.JOB_JOINED,
                    Text.placeholder("job", joined.job().nameIn(languageOf(player))),
                    Text.placeholder("level_number", "1"),
                    Text.placeholder("experience", "0"));
            return;
        }
        messages.send(
                player,
                Keys.JOB_NOT_QUALIFIED,
                Text.placeholder("job", job.get().nameIn(languageOf(player))));
    }

    private void buy(MenuActionContext context) {
        Player player = context.player();
        Optional<ShopEntry> line = entry(context.context(), ShopEntry.class);
        if (line.isEmpty()) {
            return;
        }
        BuyFromShop.Outcome outcome = shop.buy(player.getUniqueId(), line.get().id());
        if (outcome instanceof BuyFromShop.Outcome.NotEnoughPoints poor) {
            messages.send(
                    player,
                    Keys.SHOP_NOT_ENOUGH_POINTS,
                    Text.placeholder("entry", poor.entry().nameIn(languageOf(player))),
                    Text.placeholder("cost", PaymentFeedback.format(poor.cost())),
                    Text.placeholder("points", PaymentFeedback.format(poor.held())));
        }
    }

    private void claimReward(MenuActionContext context) {
        Player player = context.player();
        Optional<LevelReward> reward = entry(context.context(), LevelReward.class);
        Optional<Job> job = jobOf(context.context());
        if (reward.isEmpty() || job.isEmpty() || reward.get().automatic()) {
            return;
        }
        LevelReward taken = reward.get();
        if (levelIn(context.context()) < taken.level()) {
            messages.send(
                    player, Keys.REWARD_NOT_REACHED, Text.placeholder("level_number", String.valueOf(taken.level())));
            return;
        }
        Map<String, String> values = Map.of(
                "player", player.getName(), "job", job.get().id().value(), "level", String.valueOf(taken.level()));
        if (claims.claimed(player.getUniqueId(), job.get().id(), taken.level())
                || !rewards.allows(player.getUniqueId(), taken.requirements(), values)) {
            return;
        }
        if (!claims.claim(player.getUniqueId(), job.get().id(), taken.level())) {
            return;
        }
        rewards.run(player.getUniqueId(), taken.actions(), values);
        messages.send(
                player,
                Keys.REWARD_CLAIMED,
                Text.placeholder("job", job.get().nameIn(languageOf(player))),
                Text.placeholder("level_number", String.valueOf(taken.level())));
        windows.open(player, MENU_LEVELS, job.get().id());
    }

    private boolean claimedIn(MenuContext context, LevelReward reward) {
        return jobOf(context)
                .map(job -> claims.claimed(context.viewer().getUniqueId(), job.id(), reward.level()))
                .orElse(false);
    }

    private void leave(MenuActionContext context) {
        Player player = context.player();
        Optional<Job> job = jobOf(context.context());
        if (job.isEmpty()) {
            return;
        }
        player.closeInventory();
        LeaveJob.Outcome outcome =
                leaveJob.leave(player.getUniqueId(), job.get().id().value());
        if (outcome instanceof LeaveJob.Outcome.Left left) {
            messages.send(
                    player,
                    Keys.JOB_LEFT,
                    Text.placeholder("job", left.job().nameIn(languageOf(player))),
                    Text.placeholder("cost", PaymentFeedback.format(left.cost())),
                    Text.placeholder("experience", PaymentFeedback.format(left.archivedExperience())));
            return;
        }
        if (outcome instanceof LeaveJob.Outcome.CannotAfford poor) {
            messages.send(
                    player,
                    Keys.JOB_LEAVE_UNPAID,
                    Text.placeholder("job", poor.job().nameIn(languageOf(player))),
                    Text.placeholder("cost", PaymentFeedback.format(poor.cost())));
        }
    }

    private List<?> pricedActions(MenuContext context) {
        return jobOf(context).map(job -> job.prices().all()).orElse(List.of());
    }

    private List<?> levelRewards(MenuContext context) {
        return jobOf(context).map(Job::rewards).orElse(List.of());
    }

    private List<Leaderboards.Row> topRows(MenuContext context) {
        Optional<Job> job = jobOf(context);
        return job.isPresent() ? leaderboards.of(job.get().id()) : leaderboards.overall();
    }

    private List<?> liveBoosters(MenuContext context) {
        return boosters.everyLiveBooster(context.viewer().getUniqueId(), clock.millis());
    }

    private Optional<Job> jobOf(MenuContext context) {
        Optional<Job> entry = entry(context, Job.class);
        if (entry.isPresent()) {
            return entry;
        }
        Object subject = context.subjectRaw().orElse(null);
        if (subject instanceof JobId id) {
            return catalogue.byId(id);
        }
        return subject instanceof Job job ? Optional.of(job) : Optional.empty();
    }

    private static <T> Optional<T> entry(MenuContext context, Class<T> type) {
        return context.entry().filter(type::isInstance).map(type::cast);
    }

    private boolean holds(MenuContext context) {
        return jobOf(context)
                .map(job -> repository.of(context.viewer().getUniqueId()).holds(job.id()))
                .orElse(false);
    }

    private int levelIn(MenuContext context) {
        return jobOf(context)
                .flatMap(job -> repository
                        .of(context.viewer().getUniqueId())
                        .in(job.id())
                        .map(employment -> employment.levelOn(job.curve())))
                .orElse(0);
    }

    private double experienceIn(MenuContext context) {
        return jobOf(context)
                .flatMap(job -> repository.of(context.viewer().getUniqueId()).in(job.id()))
                .map(Employment::experience)
                .orElse(0.0);
    }

    private String seatsLeft(MenuContext context) {
        return jobOf(context)
                .map(job -> job.hasSeatLimit()
                        ? String.valueOf(Math.max(
                                0, job.seats() - repository.seatsTaken().getOrDefault(job.id(), 0)))
                        : "")
                .orElse("");
    }

    private String leaveCost(MenuContext context) {
        return jobOf(context)
                .flatMap(job -> leaveJob.costFor(context.viewer().getUniqueId(), job.id()))
                .map(PaymentFeedback::format)
                .orElse("0");
    }

    private String wageOf(MenuContext context, Currency currency) {
        Optional<PricedAction> action = entry(context, PricedAction.class);
        if (action.isEmpty()) {
            return "0";
        }
        int level = Math.max(1, levelIn(context));
        return action.get()
                .wage(currency)
                .map(wage -> PaymentFeedback.format(wage.evaluate(Variables.of(java.util.Map.of(
                        "level", (double) action.get().payLevel(level), "raw_level", (double) level)))))
                .orElse("0");
    }

    private static String readable(String id) {
        return id.replace('_', ' ');
    }

    private String rewardState(MenuContext context) {
        Optional<LevelReward> reward = entry(context, LevelReward.class);
        if (reward.isEmpty()) {
            return "locked";
        }
        int level = levelIn(context);
        if (level >= reward.get().level()) {
            if (reward.get().automatic() || claimedIn(context, reward.get())) {
                return "unlocked";
            }
            return "unclaimed";
        }
        return level + 1 == reward.get().level() ? "in-progress" : "locked";
    }

    private static String kindOf(Booster booster) {
        return switch (booster) {
            case Booster.ByPermission ignored -> "permission";
            case Booster.Timed ignored -> "timed";
            case Booster.Scheduled ignored -> "scheduled";
        };
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(Locale.ROOT);
    }

    public static List<Window> shipped() {
        List<Window> found = new ArrayList<>();
        found.add(new Window(MENU_JOBS, 5));
        found.add(new Window(MENU_JOB, 6));
        found.add(new Window(MENU_LEVELS, 6));
        found.add(new Window(MENU_QUIT, 3));
        found.add(new Window(MENU_TOP, 6));
        found.add(new Window(MENU_BOOSTERS, 3));
        found.add(new Window(MENU_SHOP, 5));
        found.add(new Window(ContractMenus.MENU_CONTRACTS, 5));
        found.add(new Window(ContractMenus.MENU_CONTRACT, 5));
        found.add(new Window(ContractMenus.MENU_REPORT, 6));
        found.add(new Window(JobEditor.MENU, 6));
        return List.copyOf(found);
    }

    public record Window(String id, int rows) {}
}
