package com.uxplima.jobs.bootstrap;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.jobs.adapter.inbound.command.AdminActions;
import com.uxplima.jobs.adapter.inbound.command.AdminCommand;
import com.uxplima.jobs.adapter.inbound.command.BoardSuggestions;
import com.uxplima.jobs.adapter.inbound.command.ContractCommand;
import com.uxplima.jobs.adapter.inbound.command.ContractSuggestions;
import com.uxplima.jobs.adapter.inbound.command.JobSuggestions;
import com.uxplima.jobs.adapter.inbound.command.JobsCommand;
import com.uxplima.jobs.adapter.inbound.command.LanguageSuggestions;
import com.uxplima.jobs.adapter.inbound.command.Leaderboards;
import com.uxplima.jobs.adapter.inbound.command.PayoutReport;
import com.uxplima.jobs.adapter.inbound.command.ZoneActions;
import com.uxplima.jobs.adapter.inbound.gui.ContractMenus;
import com.uxplima.jobs.adapter.inbound.gui.EditorLayouts;
import com.uxplima.jobs.adapter.inbound.gui.JobDialogs;
import com.uxplima.jobs.adapter.inbound.gui.JobEditor;
import com.uxplima.jobs.adapter.inbound.gui.JobMenus;
import com.uxplima.jobs.adapter.inbound.gui.Windows;
import com.uxplima.jobs.adapter.inbound.listener.AnimalListener;
import com.uxplima.jobs.adapter.inbound.listener.BlockWorkListener;
import com.uxplima.jobs.adapter.inbound.listener.CampfireCooks;
import com.uxplima.jobs.adapter.inbound.listener.ChatPrefixListener;
import com.uxplima.jobs.adapter.inbound.listener.CombatListener;
import com.uxplima.jobs.adapter.inbound.listener.CraftingListener;
import com.uxplima.jobs.adapter.inbound.listener.ExploreListener;
import com.uxplima.jobs.adapter.inbound.listener.JobSessionListener;
import com.uxplima.jobs.adapter.inbound.listener.JobSignListener;
import com.uxplima.jobs.adapter.inbound.listener.LanguageListener;
import com.uxplima.jobs.adapter.inbound.listener.LastPayments;
import com.uxplima.jobs.adapter.inbound.listener.PlaceholderActions;
import com.uxplima.jobs.adapter.inbound.listener.ToolWorkListener;
import com.uxplima.jobs.adapter.inbound.listener.WandSelections;
import com.uxplima.jobs.adapter.inbound.listener.WorkReporter;
import com.uxplima.jobs.adapter.inbound.listener.ZoneBlockListener;
import com.uxplima.jobs.adapter.inbound.listener.ZoneWandListener;
import com.uxplima.jobs.adapter.outbound.AllTimeBoard;
import com.uxplima.jobs.adapter.outbound.BoardPlaceholders;
import com.uxplima.jobs.adapter.outbound.BukkitPlayerNodes;
import com.uxplima.jobs.adapter.outbound.ConditionRewardActions;
import com.uxplima.jobs.adapter.outbound.ConfiguredZones;
import com.uxplima.jobs.adapter.outbound.ContractsCatalogue;
import com.uxplima.jobs.adapter.outbound.JobPlaceholders;
import com.uxplima.jobs.adapter.outbound.JobsBoardText;
import com.uxplima.jobs.adapter.outbound.JobsCatalogue;
import com.uxplima.jobs.adapter.outbound.JobsMoney;
import com.uxplima.jobs.adapter.outbound.LevelPermissions;
import com.uxplima.jobs.adapter.outbound.LiveBoosters;
import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.adapter.outbound.PluginHealth;
import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.SeamLandClaims;
import com.uxplima.jobs.adapter.outbound.ServerClock;
import com.uxplima.jobs.adapter.outbound.SharedJobFeed;
import com.uxplima.jobs.adapter.outbound.ShopLines;
import com.uxplima.jobs.adapter.outbound.SignBoards;
import com.uxplima.jobs.adapter.outbound.SkillLevels;
import com.uxplima.jobs.adapter.outbound.ZoneEntry;
import com.uxplima.jobs.adapter.outbound.ZoneRegeneration;
import com.uxplima.jobs.adapter.outbound.ZoneWireFrame;
import com.uxplima.jobs.adapter.outbound.config.BoosterFiles;
import com.uxplima.jobs.adapter.outbound.config.ContentLines;
import com.uxplima.jobs.adapter.outbound.config.JobWriter;
import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.adapter.outbound.economy.CurrencyBackend;
import com.uxplima.jobs.adapter.outbound.economy.JobPointsWallet;
import com.uxplima.jobs.adapter.outbound.economy.JobsWallet;
import com.uxplima.jobs.adapter.outbound.economy.PlayerThread;
import com.uxplima.jobs.adapter.outbound.economy.ServerCurrencies;
import com.uxplima.jobs.adapter.outbound.storage.SqlBlockLedger;
import com.uxplima.jobs.adapter.outbound.storage.SqlContracts;
import com.uxplima.jobs.adapter.outbound.storage.SqlDecayCounters;
import com.uxplima.jobs.adapter.outbound.storage.SqlEmployments;
import com.uxplima.jobs.adapter.outbound.storage.SqlExploredChunks;
import com.uxplima.jobs.adapter.outbound.storage.SqlIncomeWindows;
import com.uxplima.jobs.adapter.outbound.storage.SqlKnownPlayers;
import com.uxplima.jobs.adapter.outbound.storage.SqlPayoutLog;
import com.uxplima.jobs.adapter.outbound.storage.SqlRewardClaims;
import com.uxplima.jobs.adapter.outbound.storage.SqlSigns;
import com.uxplima.jobs.adapter.outbound.storage.SqlZoneBlocks;
import com.uxplima.jobs.application.BuyFromShop;
import com.uxplima.jobs.application.ExperienceBoards;
import com.uxplima.jobs.application.JobBoards;
import com.uxplima.jobs.application.JoinJob;
import com.uxplima.jobs.application.LeaveJob;
import com.uxplima.jobs.application.PayForWork;
import com.uxplima.jobs.application.ResetPlayer;
import com.uxplima.jobs.application.SignContract;
import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardPresence;
import com.uxplima.uxmlib.board.BoardRecorder;
import com.uxplima.uxmlib.board.SqlBoardStore;
import com.uxplima.uxmlib.board.Standings;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimProviders;
import com.uxplima.uxmlib.claim.ClaimProvidersConfig;
import com.uxplima.uxmlib.command.annotation.AnnotatedCommands;
import com.uxplima.uxmlib.command.annotation.CommandMessages;
import com.uxplima.uxmlib.command.annotation.ConfiguredCommands;
import com.uxplima.uxmlib.command.annotation.ParamResolvers;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.condition.OperandResolver;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.content.ContentHooks;
import com.uxplima.uxmlib.content.Operands;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.hook.economy.EconomyBridge;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderExpansions;
import com.uxplima.uxmlib.hook.placeholder.PlaceholderRegistry;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.item.ItemConfig;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.MenuPlaceholders;
import com.uxplima.uxmlib.menu.providers.IconProviders;
import com.uxplima.uxmlib.menu.render.EditorRenderer;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;
import com.uxplima.uxmlib.menu.spec.MenuSpec;
import com.uxplima.uxmlib.scheduler.PaperScheduler;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.StorageCopy;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.FilePlayerLanguages;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.language.LanguageFileUpdates;
import com.uxplima.uxmlib.text.language.LanguageResolver;
import com.uxplima.uxmlib.text.language.LanguageServices;
import com.uxplima.uxmlib.text.language.Languages;
import com.uxplima.uxmlib.text.message.MessageCatalog;
import com.uxplima.uxmlib.text.message.Messages;
import com.uxplima.uxmlib.text.style.Styler;
import com.uxplima.uxmlib.text.style.Theme;
import com.uxplima.uxmlib.text.style.ThemeFiles;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

final class PluginModule {

    private static final String MESSAGES = "messages";

    private static final String THEME_FOLDER = "uxmTheme";

    private static final Duration SAVE_PERIOD = Duration.ofMinutes(5);

    private static final String MIGRATIONS = "db/migration";

    private final JavaPlugin plugin;
    private final PluginSettings settings;

    private @Nullable JobEditor editor;

    private @Nullable ActionBarManager actionBars;

    private @Nullable BossBarManager bossBars;

    private @Nullable Runnable unpublish;

    private @Nullable AnvilInput anvil;

    private @Nullable Runnable uninstallTextInput;

    private @Nullable Styler styler;

    private @Nullable Messages messages;

    private volatile Languages languages;

    private @Nullable FilePlayerLanguages store;

    private @Nullable TaskHandle saveTask;

    private @Nullable Database database;
    private com.uxplima.uxmlib.storage.sql.@org.jspecify.annotations.Nullable StorageSettings storageOpened;

    private @Nullable DataSynchronizer sync;

    private com.uxplima.uxmlib.board.@Nullable Leaderboard periodBoards;

    private @Nullable Standings boardStandings;

    private @Nullable ExperienceBoards experienceBoards;

    private @Nullable Leaderboards allTimeBoards;

    private @Nullable SqlKnownPlayers knownPlayers;

    private @Nullable JobsCatalogue catalogue;

    private @Nullable ConfiguredZones zones;

    private @Nullable ContractsCatalogue contracts;

    private @Nullable ShopLines shop;

    private @Nullable SqlContracts signatures;

    private @Nullable LiveBoosters boosters;

    private @Nullable SqlEmployments employments;

    private @Nullable SqlDecayCounters counters;

    private @Nullable SqlIncomeWindows incomeWindows;

    private @Nullable SqlPayoutLog payouts;

    private @Nullable LevelPermissions permissions;

    private ContentTargets targets = ContentTargets.none();

    private @Nullable Windows windows;

    private @Nullable MenuListener menuClicks;

    private @Nullable ZoneWireFrame wireFrame;

    private @Nullable SqlExploredChunks explored;

    private @Nullable SignBoards signWall;

    private @Nullable CampfireCooks campfires;

    private @Nullable SharedJobFeed actionFeed;

    private @Nullable JobPointsWallet points;

    private @Nullable JobsWallet currencies;

    private @Nullable JobsMoney payments;

    private final java.util.List<TaskHandle> timers = new java.util.ArrayList<>();

    PluginModule(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        Path dataFolder = plugin.getDataFolder().toPath();
        extractDefaults(dataFolder);
        this.settings = new PluginSettings(dataFolder.resolve("config.conf"));
        this.languages = readLanguages();
        ContentLines.use(languages.entries(), settings.current().defaultLocale());
    }

    void wire() {
        ContentHooks.nameItemsInFiles(ContentHooks.customItems(plugin.getServer()));
        Operands.readingSkills(ContentHooks.skillLevels(plugin.getServer()));
        this.targets = contentTargets();
        Scheduler scheduler = new PaperScheduler(plugin);
        reportLanguageProblems();

        FilePlayerLanguages chosen =
                FilePlayerLanguages.loadedFrom(plugin.getDataFolder().toPath().resolve("languages.conf"));
        this.store = chosen;

        LanguageResolver resolver =
                new LanguageResolver(() -> settings.current().language(), chosen, LanguageServices::registered);

        Messages messages = new Messages(styledCatalog(), resolver);
        this.messages = messages;
        settings.afterReload(this::reload);

        LanguageChoices choices = new LanguageChoices(
                this::foundLocales, resolver, settings.current().language());

        plugin.getServer().getPluginManager().registerEvents(new LanguageListener(resolver), plugin);
        this.saveTask = scheduler.asyncTimer(SAVE_PERIOD, SAVE_PERIOD, handle -> saveChoices());

        wireTheGame(scheduler, messages, choices);
    }

    private void wireTheGame(Scheduler scheduler, Messages messages, LanguageChoices choices) {
        Path dataFolder = plugin.getDataFolder().toPath();
        PlayerThread playerThread = PlayerThread.of(plugin.getServer(), scheduler, plugin.getSLF4JLogger());

        JobPointsWallet jobPoints = new JobPointsWallet();
        this.points = jobPoints;
        JobsWallet money = new JobsWallet(currencyBackends(jobPoints));
        this.currencies = money;

        JobsCatalogue jobs = new JobsCatalogue(dataFolder.resolve("jobs"), dataFolder.resolve("titles.conf"), money);
        this.catalogue = jobs;
        ContractsCatalogue contractFiles = new ContractsCatalogue(dataFolder.resolve("contracts"), money);
        this.contracts = contractFiles;
        ShopLines shopLines = new ShopLines(dataFolder.resolve("shop.conf"), money);
        this.shop = shopLines;
        ConfiguredZones workZones = new ConfiguredZones(
                dataFolder.resolve("zones"), settings.current().zones().enabled());
        this.zones = workZones;

        Database opened = openDatabase();
        this.database = opened;
        StorageSettings storage = settings.current().storage().settings();
        DataSynchronizer sync = DataSynchronizers.forStore(
                storage, opened, scheduler, settings.current().storage().syncEvery());
        this.sync = sync;
        Clock clock = new ServerClock();
        java.time.Clock boardClock = java.time.Clock.systemUTC();
        SqlBoardStore boardRepository =
                new SqlBoardStore(opened, storage.table("board"), storage.table("name"), plugin.getLogger());
        this.knownPlayers = new SqlKnownPlayers(opened, storage.table("name"));
        JobBoards jobBoards = new JobBoards(
                jobs, job -> new AllTimeBoard(() -> Objects.requireNonNull(allTimeBoards, "allTimeBoards"), job));
        com.uxplima.uxmlib.board.Leaderboard periods = new com.uxplima.uxmlib.board.Leaderboard(
                boardRepository,
                jobBoards::boards,
                this::nameOf,
                () -> settings.current()
                        .leaderboard()
                        .shared(
                                settings.current().storage().leaderboardSize(),
                                Duration.ofMillis(settings.current().storage().leaderboardRefreshMillis())),
                boardClock);
        this.periodBoards = periods;
        Standings standings = new Standings(boardRepository, periods);
        this.boardStandings = standings;
        BoardRecorder recorder = new BoardRecorder(boardRepository, periods, standings, scheduler::async, boardClock);
        ExperienceBoards experience = new ExperienceBoards(jobBoards, recorder::add, player -> {
            boardRepository.erase(player);
            if (standings.loaded(player)) {
                standings.load(player);
            }
            periods.refresh();
        });
        this.experienceBoards = experience;
        BoardPresence presence = new BoardPresence(standings, boardRepository);
        plugin.getServer().getPluginManager().registerEvents(presence, plugin);
        presence.loadOnline(plugin.getServer().getOnlinePlayers(), scheduler::async);

        SqlEmployments records = new SqlEmployments(
                opened, storage, scheduler, plugin.getSLF4JLogger(), this::nameOf, sync, this::unreadable);
        jobPoints.attach(pointsAccount(records));
        SqlBlockLedger blockLedger = new SqlBlockLedger(opened, storage, scheduler, plugin.getSLF4JLogger());
        SqlDecayCounters decay = new SqlDecayCounters(opened, storage, plugin.getSLF4JLogger());
        SqlIncomeWindows income = new SqlIncomeWindows(
                opened,
                storage,
                plugin.getSLF4JLogger(),
                clock::millis,
                settings.current().rules().incomeWindowMillis());
        SqlContracts signed =
                new SqlContracts(opened, storage, scheduler, plugin.getSLF4JLogger(), clock::millis, sync);
        this.signatures = signed;
        SqlZoneBlocks zoneBlocks = new SqlZoneBlocks(opened, storage, scheduler, plugin.getSLF4JLogger());
        SqlExploredChunks visited = new SqlExploredChunks(opened, storage, plugin.getSLF4JLogger());
        this.explored = visited;
        SqlSigns hanging = new SqlSigns(opened, storage, scheduler, plugin.getSLF4JLogger());
        hanging.load();
        SqlPayoutLog log = new SqlPayoutLog(
                opened,
                storage,
                plugin.getSLF4JLogger(),
                settings.current().report().enabled());
        this.employments = records;
        this.counters = decay;
        this.incomeWindows = income;
        this.payouts = log;

        BukkitPlayerNodes nodes = new BukkitPlayerNodes(plugin.getServer());
        JobsMoney wallet = new JobsMoney(
                EconomyBridge.orDummy(),
                plugin.getServer(),
                plugin.getSLF4JLogger(),
                () -> settings.current().serverAccount(),
                money,
                playerThread);
        wallet.chargeIn(settings.current().economy().currencies());
        this.payments = wallet;
        SeamLandClaims claims = new SeamLandClaims(
                detectClaims(), plugin.getServer(), settings.current().claims().enabled());
        LiveBoosters live = new LiveBoosters(opened, storage, nodes, clock, plugin.getSLF4JLogger(), sync);
        this.boosters = live;
        readBoosterFiles(live);
        live.load();

        ConditionRewardActions rewards = new ConditionRewardActions(
                plugin.getServer(),
                scheduler,
                messages,
                SkillLevels.resolving(
                        Operands.resolving(OperandResolver.ofBiFunction(PluginModule::placeholderOrSelf))),
                money,
                playerThread,
                plugin.getSLF4JLogger(),
                styler());
        LevelPermissions levelNodes = new LevelPermissions(plugin, jobs);
        this.permissions = levelNodes;

        ZoneEntry zoneEntry = new ZoneEntry(plugin.getServer(), scheduler, workZones, rewards);
        workZones.readEntryFrom(zoneEntry::allows);

        WandSelections selections = new WandSelections();
        ZoneWireFrame frame = new ZoneWireFrame(
                scheduler,
                plugin.getServer(),
                selections::frameOf,
                () -> settings.current().zones().frame());
        this.wireFrame = frame;
        ZoneWandListener wandListener = new ZoneWandListener(plugin, messages, selections, frame);
        ZoneRegeneration regeneration = new ZoneRegeneration(
                plugin.getServer(),
                scheduler,
                zoneBlocks,
                workZones,
                clock,
                () -> settings.current().zones());

        ActionBarManager actionBars = new ActionBarManager(scheduler, plugin.getServer());
        BossBarManager bossBars = new BossBarManager(scheduler, plugin.getServer());
        this.actionBars = actionBars;
        this.bossBars = bossBars;
        PaymentFeedback feedback = new PaymentFeedback(
                plugin.getServer(),
                scheduler,
                messages,
                actionBars,
                bossBars,
                jobs,
                contractFiles,
                rewards,
                levelNodes,
                plugin.getSLF4JLogger(),
                () -> settings.current().display());

        PayForWork payForWork = new PayForWork(
                new PayForWork.Ports(
                        jobs,
                        records,
                        blockLedger,
                        decay,
                        income,
                        live,
                        workZones,
                        claims,
                        nodes,
                        wallet,
                        log,
                        contractFiles,
                        signed,
                        clock),
                () -> settings.current().rules(),
                experience);
        JoinJob joinJob = new JoinJob(
                jobs,
                records,
                nodes,
                wallet,
                rewards,
                clock,
                () -> settings.current().rules());
        LeaveJob leaveJob = new LeaveJob(jobs, records, nodes, wallet, clock);
        SignContract signContract = new SignContract(contractFiles, signed, records, wallet, rewards, clock);
        BuyFromShop buyFromShop = new BuyFromShop(shopLines, jobs, records, nodes, rewards);

        MenuBindings bindings = new MenuBindings();
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(
                        new CatalogueWords(messages, styler()),
                        () -> styler().theme(),
                        bindings.placeholders(),
                        IconProviders.defaults()),
                bindings.conditions());
        BedrockDetector bedrock = BedrockDetector.forServer(plugin.getServer());
        if (!"none".equals(bedrock.backend())) {
            plugin.getSLF4JLogger().info("Bedrock players are drawn a native form, through {}.", bedrock.backend());
        }
        EditorRenderer editorRenderer =
                new EditorRenderer(new CatalogueWords(messages, styler()), () -> styler().theme());
        Menus engine = Menus.builder(renderer, scheduler, bindings.lists())
                .editorRenderer(editorRenderer)
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(bedrock, BedrockScreen.forServer(plugin.getServer()))
                .build();
        MenuBasics.register(bindings, engine);
        MenuPlaceholders.registerPaging(bindings.placeholders());
        MenuSoundsFile menuSounds =
                MenuSoundsFile.read(plugin.getDataFolder().toPath().resolve("config.conf"), "menu.sounds");
        settings.afterReload(menuSounds::reload);
        MenuListener clicks = MenuListener.builder(
                        renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(menuSounds)
                .build();
        clicks.install();
        this.menuClicks = clicks;
        Windows openWindows = new Windows(engine, messages, dataFolder, Log.of(plugin.getLogger()));
        this.windows = openWindows;

        SharedJobFeed feed = new SharedJobFeed(plugin);
        feed.publish();
        this.actionFeed = feed;

        LastPayments lastPayments = new LastPayments();
        CampfireCooks campfires = new CampfireCooks();
        this.campfires = campfires;
        WorkReporter reporter =
                new WorkReporter(payForWork, records, feedback, scheduler, plugin.getSLF4JLogger(), lastPayments, feed);
        Leaderboards boards =
                new Leaderboards(records, jobs, settings.current().storage().leaderboardSize());
        this.allTimeBoards = boards;
        SqlRewardClaims rewardClaims = new SqlRewardClaims(opened, storage, scheduler, plugin.getSLF4JLogger());
        plugin.getServer().getPluginManager().registerEvents(rewardClaims, plugin);
        JobMenus menus = new JobMenus(
                bindings,
                openWindows,
                messages,
                jobs,
                records,
                joinJob,
                leaveJob,
                boards,
                live,
                buyFromShop,
                clock,
                rewardClaims,
                rewards);
        PayoutReport payoutReport =
                new PayoutReport(log, clock, () -> settings.current().report().windowMillis());
        JobDialogs dialogs = new JobDialogs(messages, () -> settings.current().dialogs());
        ContractMenus contractMenus = new ContractMenus(
                bindings, openWindows, messages, contractFiles, jobs, signed, signContract, payoutReport, clock);
        this.editor = settings.current().editorEnabled()
                ? buildEditor(dataFolder, scheduler, bindings, openWindows, engine, messages)
                : null;
        readWindows();
        reportWindowProblems(bindings, openWindows);

        registerPlaceholders(jobs, records, live, income, signed, nodes, joinJob, clock, workZones);
        registerListeners(
                nodes,
                records,
                decay,
                signed,
                income,
                levelNodes,
                feedback,
                lastPayments,
                reporter,
                scheduler,
                zoneEntry,
                campfires,
                jobs,
                messages,
                clock);
        registerZones(wandListener, workZones, zoneBlocks, scheduler, clock, regeneration, zoneEntry);
        registerOffWorldSources(reporter, jobs, records, visited, scheduler, clock);
        SignBoards signBoards = new SignBoards(plugin.getServer(), scheduler, messages, hanging, jobs, records, boards);
        this.signWall = signBoards;
        registerSigns(hanging, signBoards, jobs, joinJob, messages, scheduler);
        startTimers(scheduler, decay, income, log, boards, blockLedger, nodes);
        timers.add(scheduler.asyncTimer(
                Duration.ZERO,
                Duration.ofMillis(settings.current().storage().leaderboardRefreshMillis()),
                handle -> periods.refresh()));
        timers.add(payoutReport.refreshEvery(
                scheduler, Duration.ofMillis(settings.current().storage().leaderboardRefreshMillis())));
        registerCommands(
                scheduler,
                messages,
                choices,
                jobs,
                records,
                joinJob,
                leaveJob,
                feedback,
                lastPayments,
                live,
                boards,
                clock,
                menus,
                buyFromShop,
                contractFiles,
                signed,
                signContract,
                contractMenus,
                dialogs,
                payoutReport,
                signBoards,
                new AdminActions(
                        plugin.getServer(), jobs, records, live, blockLedger, decay, log, messages, clock, targets),
                new ZoneActions(
                        workZones,
                        zoneBlocks,
                        wandListener,
                        selections,
                        regeneration,
                        messages,
                        plugin.getSLF4JLogger(),
                        () -> settings.current().zones(),
                        dialogs));
    }

    private void registerListeners(
            BukkitPlayerNodes nodes,
            SqlEmployments records,
            SqlDecayCounters decay,
            SqlContracts signed,
            SqlIncomeWindows income,
            LevelPermissions levelNodes,
            PaymentFeedback feedback,
            LastPayments lastPayments,
            WorkReporter reporter,
            Scheduler scheduler,
            ZoneEntry zoneEntry,
            CampfireCooks campfires,
            JobsCatalogue jobs,
            Messages words,
            Clock clock) {
        org.bukkit.plugin.PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(records, plugin);
        events.registerEvents(new BlockWorkListener(reporter, settings::current, targets), plugin);
        events.registerEvents(new CombatListener(reporter, records, plugin, settings::current, targets), plugin);
        events.registerEvents(new CraftingListener(reporter, campfires, plugin.getServer(), clock, targets), plugin);
        events.registerEvents(new AnimalListener(reporter, targets), plugin);
        events.registerEvents(
                new ChatPrefixListener(
                        records, jobs, words, () -> settings.current().display()),
                plugin);
        events.registerEvents(new ToolWorkListener(reporter), plugin);
        events.registerEvents(
                new JobSessionListener(
                        nodes,
                        decay,
                        signed,
                        income,
                        levelNodes,
                        feedback,
                        lastPayments,
                        records,
                        scheduler,
                        zoneEntry),
                plugin);
    }

    private void registerSigns(
            SqlSigns hanging,
            SignBoards signBoards,
            JobsCatalogue jobs,
            JoinJob joinJob,
            Messages messages,
            Scheduler scheduler) {
        plugin.getServer()
                .getPluginManager()
                .registerEvents(
                        new JobSignListener(
                                messages,
                                hanging,
                                signBoards,
                                jobs,
                                joinJob,
                                () -> settings.current().signs(),
                                scheduler),
                        plugin);
        timers.add(signBoards.every(Duration.ofMillis(settings.current().signs().refreshMillis())));
    }

    private void registerOffWorldSources(
            WorkReporter reporter,
            JobsCatalogue jobs,
            SqlEmployments records,
            SqlExploredChunks visited,
            Scheduler scheduler,
            Clock clock) {
        plugin.getServer()
                .getPluginManager()
                .registerEvents(new ExploreListener(reporter, jobs, visited, scheduler, clock), plugin);
        PlaceholderActions placeholders = new PlaceholderActions(
                plugin.getServer(),
                scheduler,
                reporter,
                jobs,
                records,
                clock,
                PluginModule::placeholderOf,
                () -> settings.current().placeholderActions());
        plugin.getServer().getPluginManager().registerEvents(placeholders, plugin);
        timers.add(placeholders.start());
    }

    private static String placeholderOrSelf(org.bukkit.entity.@Nullable Player player, String template) {
        return player == null ? template : placeholderOf(player, template);
    }

    private static String placeholderOf(org.bukkit.entity.Player player, String template) {
        return com.uxplima.uxmlib.hook.PlaceholderApi.isAvailable()
                ? com.uxplima.uxmlib.hook.PlaceholderApi.apply(player, template)
                : template;
    }

    private void registerZones(
            ZoneWandListener wand,
            ConfiguredZones workZones,
            SqlZoneBlocks zoneBlocks,
            Scheduler scheduler,
            Clock clock,
            ZoneRegeneration regeneration,
            ZoneEntry zoneEntry) {
        org.bukkit.plugin.PluginManager events = plugin.getServer().getPluginManager();
        events.registerEvents(wand, plugin);
        events.registerEvents(new ZoneBlockListener(workZones, zoneBlocks, scheduler, clock, targets), plugin);
        timers.add(
                regeneration.every(Duration.ofMillis(settings.current().zones().regenerationIntervalMillis())));
        timers.add(scheduler.globalTimer(nodeRefresh(), nodeRefresh(), handle -> zoneEntry.refreshEveryone()));
    }

    private void startTimers(
            Scheduler scheduler,
            SqlDecayCounters decay,
            SqlIncomeWindows income,
            SqlPayoutLog log,
            Leaderboards boards,
            SqlBlockLedger blockLedger,
            BukkitPlayerNodes nodes) {
        Duration flush = Duration.ofMillis(settings.current().storage().flushMillis());
        timers.add(scheduler.asyncTimer(flush, flush, handle -> {
            decay.flush();
            income.flush();
            log.flush();
            CampfireCooks loaded = campfires;
            if (loaded != null) {
                loaded.prune(System.currentTimeMillis());
            }
        }));
        timers.add(boards.refreshEvery(
                scheduler, Duration.ofMillis(settings.current().storage().leaderboardRefreshMillis())));
        Duration prunePeriod = Duration.ofMillis(settings.current().retention().prunePeriodMillis());
        timers.add(scheduler.asyncTimer(prunePeriod, prunePeriod, handle -> prune(blockLedger, decay, log)));
        timers.add(scheduler.globalTimer(nodeRefresh(), nodeRefresh(), handle -> nodes.refreshEveryone(scheduler)));
    }

    private void prune(SqlBlockLedger blockLedger, SqlDecayCounters decay, SqlPayoutLog log) {
        PluginSettings.Retention retention = settings.current().retention();
        long now = System.currentTimeMillis();
        int ledgerRows = retention.ledgerMillis() > 0 ? blockLedger.pruneBefore(now - retention.ledgerMillis()) : 0;
        int decayRows = retention.decayMillis() > 0 ? decay.pruneBefore(now - retention.decayMillis()) : 0;
        int payoutRows = retention.payoutMillis() > 0 ? log.pruneBefore(now - retention.payoutMillis()) : 0;
        int chunkRows = pruneExplored(retention, now);
        plugin.getSLF4JLogger()
                .info(
                        "The prune dropped {} ledger rows, {} decay counters, {} payout rows and {} explored chunks",
                        ledgerRows,
                        decayRows,
                        payoutRows,
                        chunkRows);
    }

    private int pruneExplored(PluginSettings.Retention retention, long now) {
        SqlExploredChunks visited = explored;
        if (visited == null) {
            return 0;
        }
        int dropped = retention.exploredMillis() > 0 ? visited.pruneBefore(now - retention.exploredMillis()) : 0;
        return dropped + visited.trimTo(retention.exploredRowsPerPlayer());
    }

    private Database openDatabase() {
        StorageSettings where = settings.current().storage().settings();
        Database opened = where.open(plugin.getDataFolder().toPath(), plugin.getName());
        this.storageOpened = where;
        Consumer<Database> migrate = into ->
                where.migrate(into, SchemaMigrations.load(getClass().getClassLoader(), MIGRATIONS), "employment");
        StorageCopy.atStart(where, plugin.getDataFolder().toPath(), migrate, opened);
        return opened;
    }

    private ClaimProvider detectClaims() {
        Log log = Log.of(plugin.getLogger());
        return ClaimProviders.detectAll(
                ClaimProvidersConfig.from(settings.current().claims().source(), log), plugin, plugin.getServer(), log);
    }

    private void readBoosterFiles(LiveBoosters live) {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            live.useFiles(
                    BoosterFiles.permissionBoosters(dataFolder.resolve("boosters.conf")),
                    BoosterFiles.scheduled(dataFolder.resolve("schedule.conf")));
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().error("Cannot read the booster files. No booster is running.", unreadable);
            live.useFiles(java.util.List.of(), java.util.List.of());
        }
    }

    private java.util.List<CurrencyBackend> currencyBackends(JobPointsWallet jobPoints) {
        return ServerCurrencies.of(
                settings.current().economy().options(),
                plugin.getName(),
                jobPoints,
                System.getLogger(plugin.getName()),
                problem -> plugin.getSLF4JLogger().warn("{}", problem));
    }

    private JobPointsWallet.Account pointsAccount(SqlEmployments records) {
        return new JobPointsWallet.Account() {

            @Override
            public double balanceOf(java.util.UUID player) {
                return records.of(player).points();
            }

            @Override
            public boolean spend(java.util.UUID player, double amount) {
                com.uxplima.jobs.domain.PlayerJobs held = records.of(player);
                if (held.points() < amount) {
                    return false;
                }
                records.save(player, held.withPoints(held.points() - amount));
                return true;
            }

            @Override
            public boolean give(java.util.UUID player, double amount) {
                com.uxplima.jobs.domain.PlayerJobs held = records.of(player);
                records.save(player, held.withPoints(held.points() + amount));
                return true;
            }
        };
    }

    private void registerPlaceholders(
            JobsCatalogue jobs,
            SqlEmployments records,
            LiveBoosters live,
            SqlIncomeWindows income,
            SqlContracts signed,
            BukkitPlayerNodes nodes,
            JoinJob joinJob,
            Clock clock,
            ConfiguredZones workZones) {
        this.unpublish = PlaceholderExpansions.registered(
                        JobPlaceholders.IDENTIFIER,
                        new PlaceholderRegistry()
                                .fallback(new JobPlaceholders(
                                        jobs,
                                        records,
                                        live,
                                        income,
                                        signed,
                                        nodes,
                                        joinJob,
                                        clock,
                                        jobs::titles,
                                        () -> settings.current().rules(),
                                        workZones,
                                        new BoardPlaceholders(
                                                new BoardAnswers(
                                                        Objects.requireNonNull(periodBoards, "periodBoards"),
                                                        Objects.requireNonNull(boardStandings, "boardStandings"),
                                                        new JobsBoardText((key, reader, values) -> wordFor(
                                                                key,
                                                                reader == null
                                                                        ? null
                                                                        : plugin.getServer()
                                                                                .getOfflinePlayer(reader),
                                                                values)),
                                                        () -> settings.current()
                                                                .leaderboard()
                                                                .emptyHead()),
                                                Objects.requireNonNull(periodBoards, "periodBoards"),
                                                jobs,
                                                records))),
                        "UXPLIMA",
                        plugin.getPluginMeta().getVersion())
                .orElse(null);
    }

    private JobEditor buildEditor(
            Path dataFolder,
            Scheduler scheduler,
            MenuBindings bindings,
            Windows openWindows,
            Menus engine,
            Messages built) {
        AnvilInput anvilInput = new AnvilInput(plugin);
        anvilInput.install();
        this.anvil = anvilInput;
        CatalogueWords words = new CatalogueWords(built, styler());
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                dataFolder,
                anvilInput,
                words,
                scheduler,
                Log.of(plugin.getLogger()),
                BedrockDetector.forServer(plugin.getServer()),
                BedrockScreen.forServer(plugin.getServer()));
        this.uninstallTextInput = input.uninstall();
        JobWriter writer = new JobWriter(
                dataFolder.resolve("jobs"),
                getClass().getClassLoader(),
                problem -> plugin.getSLF4JLogger().warn("{}", problem));
        return new JobEditor(
                bindings,
                openWindows,
                engine,
                built,
                styler(),
                Objects.requireNonNull(catalogue, "the catalogue is read before the editor is built"),
                writer,
                input.textInput()::prompt,
                words,
                dataFolder,
                this::reloadContent,
                scheduler);
    }

    private ContentTargets contentTargets() {
        ContentTargets found = new ContentTargets(
                ContentHooks.customItems(plugin.getServer()),
                ContentHooks.customMobs(plugin.getServer()),
                ContentHooks.customHarvests(plugin.getServer()),
                ContentHooks.petOwners(plugin.getServer()));
        if (found.active()) {
            plugin.getSLF4JLogger().info("Custom content is priced by its own id: another plugin answered.");
        }
        return found;
    }

    private void readWindows() {
        Windows open = windows;
        if (open == null) {
            return;
        }
        for (JobMenus.Window window : JobMenus.shipped()) {
            open.read(window.id(), window.rows());
        }
    }

    private void reportWindowProblems(MenuBindings bindings, Windows open) {
        for (String unanswered : bindings.validate(open.specs())) {
            plugin.getSLF4JLogger().warn("A window file names '{}', and nothing answers it.", unanswered);
        }
        for (MenuSpec spec : open.specs()) {
            for (String button : Windows.overwritten(spec)) {
                plugin.getSLF4JLogger()
                        .warn("'{}' sits in a slot the list is paged through, so a page turn writes over it.", button);
            }
        }
    }

    private static java.util.List<String> boardWords(JobsCatalogue jobs) {
        java.util.List<String> words = new java.util.ArrayList<>();
        jobs.all().forEach(job -> words.add(job.id().value()));
        words.add(JobBoards.TOTAL);
        return java.util.List.copyOf(words);
    }

    private String wordFor(Keys key, org.bukkit.@Nullable OfflinePlayer viewer, java.util.Map<String, String> values) {
        org.bukkit.entity.Player online = viewer == null ? null : viewer.getPlayer();
        net.kyori.adventure.audience.Audience reader =
                online == null ? net.kyori.adventure.audience.Audience.empty() : online;
        net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[] filled = values.entrySet().stream()
                .map(entry -> com.uxplima.uxmlib.text.Text.placeholder(entry.getKey(), entry.getValue()))
                .toArray(net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]::new);
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(Objects.requireNonNull(messages, "messages").render(reader, key, filled));
    }

    private String nameOf(java.util.UUID player) {
        org.bukkit.OfflinePlayer known = plugin.getServer().getOfflinePlayer(player);
        String name = known.getName();
        return name == null ? player.toString() : name;
    }

    private void takeThePlaceholdersDown() {
        if (unpublish != null) {
            unpublish.run();
            unpublish = null;
        }
    }

    private void takeTheBarsDown() {
        if (actionBars != null) {
            actionBars.close();
            actionBars = null;
        }
        if (bossBars != null) {
            bossBars.close();
            bossBars = null;
        }
    }

    void shutdown() {
        takeTheBarsDown();
        takeThePlaceholdersDown();
        ItemConfig.forgetItemSource();
        Operands.forgetEverything();
        takeTheWindowsDown();
        stopWhatRuns();
        writeWhatIsHeld();
        if (sync != null) {
            sync.close();
            sync = null;
        }
        if (database != null) {
            database.close();
            database = null;
        }
    }

    private void takeTheWindowsDown() {
        if (uninstallTextInput != null) {
            uninstallTextInput.run();
            uninstallTextInput = null;
        }
        if (anvil != null) {
            anvil.uninstall();
            anvil = null;
        }
        editor = null;
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
        if (menuClicks != null) {
            menuClicks.uninstall();
            menuClicks = null;
        }
        if (wireFrame != null) {
            wireFrame.stopAll();
            wireFrame = null;
        }
    }

    private void stopWhatRuns() {
        timers.forEach(TaskHandle::cancel);
        timers.clear();
        saveChoices();
        store = null;
    }

    private void writeWhatIsHeld() {
        if (permissions != null) {
            permissions.clearAll();
        }
        if (employments != null) {
            employments.flush();
        }
        if (signatures != null) {
            signatures.flush();
        }
        if (counters != null) {
            counters.flush();
        }
        if (incomeWindows != null) {
            incomeWindows.flush();
        }
        if (payouts != null) {
            payouts.flush();
        }
        explored = null;
        signWall = null;
        campfires = null;
        if (actionFeed != null) {
            actionFeed.withdraw();
            actionFeed = null;
        }
    }

    private Duration nodeRefresh() {
        return Duration.ofMillis(settings.current().permissions().refreshMillis());
    }

    private void saveChoices() {
        FilePlayerLanguages open = store;
        if (open == null || !open.dirty()) {
            return;
        }
        try {
            open.save();
        } catch (RuntimeException unwritable) {
            plugin.getSLF4JLogger().warn("Cannot write the language store.", unwritable);
        }
    }

    private void registerCommands(
            Scheduler scheduler,
            Messages messages,
            LanguageChoices choices,
            JobsCatalogue jobs,
            SqlEmployments records,
            JoinJob joinJob,
            LeaveJob leaveJob,
            PaymentFeedback feedback,
            LastPayments lastPayments,
            LiveBoosters live,
            Leaderboards boards,
            Clock clock,
            JobMenus menus,
            BuyFromShop buyFromShop,
            ContractsCatalogue contractFiles,
            SqlContracts signed,
            SignContract signContract,
            ContractMenus contractMenus,
            JobDialogs dialogs,
            PayoutReport payoutReport,
            SignBoards signBoards,
            AdminActions actions,
            ZoneActions zoneActions) {
        ConfiguredCommands commands =
                ConfiguredCommands.load(plugin.getDataFolder().toPath().resolve("commands.conf"));
        ParamResolvers resolvers = ParamResolvers.withDefaults()
                .messages(CommandMessages.fromCatalogue(messages))
                .replacer(FromConfig.class, commands.replacer())
                .suggestions(LanguageSuggestions.KEY, new LanguageSuggestions(choices))
                .suggestions(JobSuggestions.KEY, new JobSuggestions(jobs))
                .suggestions(ContractSuggestions.KEY, new ContractSuggestions(contractFiles))
                .suggestions(BoardSuggestions.BOARD, new BoardSuggestions(() -> boardWords(jobs)))
                .suggestions(
                        BoardSuggestions.PERIOD,
                        new BoardSuggestions(() -> settings.current().leaderboard().periods().stream()
                                .sorted()
                                .map(BoardPeriod::word)
                                .toList()));

        if (commands.isEnabled(JobsCommand.KEY, "jobs")) {
            AnnotatedCommands.register(
                    plugin,
                    new JobsCommand(
                            jobs,
                            records,
                            joinJob,
                            leaveJob,
                            dialogs,
                            messages,
                            feedback,
                            lastPayments,
                            live,
                            boards,
                            Objects.requireNonNull(periodBoards, "periodBoards"),
                            () -> settings.current().leaderboard().chatLines(),
                            clock,
                            menus,
                            buyFromShop),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(ContractCommand.KEY, "contracts")) {
            AnnotatedCommands.register(
                    plugin,
                    new ContractCommand(contractFiles, signed, signContract, messages, clock, contractMenus, dialogs),
                    resolvers,
                    scheduler);
        }
        if (commands.isEnabled(AdminCommand.KEY, "uxmjobs")) {
            AnnotatedCommands.register(
                    plugin,
                    new AdminCommand(
                            settings,
                            messages,
                            choices,
                            plugin.getPluginMeta().getVersion(),
                            actions,
                            zoneActions,
                            contractMenus,
                            payoutReport,
                            signBoards,
                            editor,
                            this::reloadContent,
                            this::healthChecks,
                            scheduler,
                            new ResetPlayer(
                                    Objects.requireNonNull(employments, "employments"),
                                    Objects.requireNonNull(knownPlayers, "knownPlayers"),
                                    Objects.requireNonNull(experienceBoards, "experienceBoards"))),
                    resolvers,
                    scheduler);
        }
    }

    private net.kyori.adventure.text.Component unreadable() {
        Messages open = Objects.requireNonNull(messages, "messages");
        return open.render(open.catalog().defaultLocale(), null, Keys.JOB_UNREADABLE);
    }

    private List<com.uxplima.uxmlib.health.HealthCheck> healthChecks() {
        Windows menus = this.windows;
        Database opened = this.database;
        com.uxplima.uxmlib.storage.sql.StorageSettings openedWith = this.storageOpened;
        JobsCatalogue read = this.catalogue;
        JobsWallet money = this.currencies;
        ConfiguredZones drawn = this.zones;
        return List.of(
                PluginHealth.storage(
                        () -> opened != null && opened.ping(),
                        () -> opened == null || openedWith == null ? "not open" : openedWith.describe(opened)),
                PluginHealth.jobs(() -> read == null ? 0 : read.all().size()),
                PluginHealth.currencies(
                        () -> money == null ? List.of() : money.answering(),
                        () -> money == null ? List.of() : money.absent()),
                PluginHealth.zones(
                        () -> settings.current().zones().enabled(),
                        () -> drawn == null ? 0 : drawn.all().size()),
                PluginHealth.windows(() -> menus == null ? 0 : menus.specs().size()),
                PluginHealth.placeholders(() -> unpublish != null));
    }

    private void reloadContent() {
        if (catalogue != null) {
            catalogue.reload();
        }
        if (contracts != null) {
            contracts.reload();
        }
        if (shop != null) {
            shop.reload();
        }
        readWindows();
        if (zones != null) {
            zones.reload();
        }
        if (signWall != null) {
            signWall.redrawAllSoon(count -> {});
        }
        if (boosters != null) {
            readBoosterFiles(boosters);
        }
    }

    private Set<Locale> foundLocales() {
        return languages.locales();
    }

    private Languages readLanguages() {
        return Languages.load(
                plugin.getDataFolder().toPath().resolve(MESSAGES),
                settings.current().defaultLocale(),
                getClass().getClassLoader(),
                MESSAGES);
    }

    private void reportLanguageProblems() {
        for (String problem : languages.problems()) {
            plugin.getSLF4JLogger().warn(problem);
        }
    }

    private Styler styler() {
        if (styler == null) {
            styler = new Styler(loadTheme());
        }
        return styler;
    }

    private Theme loadTheme() {
        Path dataFolder = plugin.getDataFolder().toPath();
        try {
            return ThemeFiles.load(ThemeFiles.shared(dataFolder, THEME_FOLDER), ThemeFiles.own(dataFolder));
        } catch (ConfigurateException | IllegalArgumentException unreadableTheme) {
            plugin.getSLF4JLogger().warn("Cannot read theme.conf. The shipped palette is used.", unreadableTheme);
            return Theme.defaults();
        }
    }

    private MessageCatalog styledCatalog() {
        Map<Locale, Map<String, String>> entries = languages.entries();
        return styler().style(
                        languages.catalog(),
                        List.of(Keys.values()),
                        entries,
                        settings.current().defaultLocale());
    }

    private void reload() {
        if (messages == null) {
            return;
        }
        if (currencies != null && points != null) {
            currencies.use(currencyBackends(points));
        }
        if (payments != null) {
            payments.chargeIn(settings.current().economy().currencies());
        }
        this.languages = readLanguages();
        ContentLines.use(languages.entries(), settings.current().defaultLocale());
        reportLanguageProblems();
        styler().reload(loadTheme());
        messages.reload(styledCatalog());
    }

    private void mergeShippedConfig(Path dataFolder) {
        Path file = dataFolder.resolve("config.conf");
        if (!Files.isRegularFile(file)) {
            return;
        }
        try {
            if (PluginSettings.bringUpToDate(file, getClass().getClassLoader())) {
                plugin.getSLF4JLogger()
                        .info("config.conf has the keys this release adds. Nothing you wrote changed, and the"
                                + " file as it was is in backups/.");
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger().warn("config.conf could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void splitFeatureFiles(Path dataFolder) {
        try {
            List<String> moved = FeatureFiles.moveOut(dataFolder.resolve("config.conf"), PluginSettings.FEATURE_FILES);
            if (!moved.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info("Moved these settings out of config.conf into their own files: {}.", moved);
            }
            for (String block : PluginSettings.FEATURE_FILES) {
                saveIfAbsent(dataFolder, FeatureFiles.file(block));
            }
            List<String> added = PluginSettings.bringFeatureFilesUpToDate(
                    dataFolder, getClass().getClassLoader());
            if (!added.isEmpty()) {
                plugin.getSLF4JLogger()
                        .info(
                                "{} have the keys this release adds. Nothing you wrote changed, and each file as it"
                                        + " was is in backups/.",
                                added);
            }
        } catch (RuntimeException unreadable) {
            plugin.getSLF4JLogger()
                    .warn("The feature files could not be brought up to date: {}", unreadable.getMessage());
        }
    }

    private void extractDefaults(Path dataFolder) {
        saveIfAbsent(dataFolder, "config.conf");
        mergeShippedConfig(dataFolder);
        splitFeatureFiles(dataFolder);
        saveIfAbsent(dataFolder, "commands.conf");
        saveIfAbsent(dataFolder, "boosters.conf");
        saveIfAbsent(dataFolder, "schedule.conf");
        saveIfAbsent(dataFolder, "shop.conf");
        saveIfAbsent(dataFolder, "titles.conf");
        for (JobMenus.Window window : JobMenus.shipped()) {
            saveIfAbsent(dataFolder, "menus/" + window.id() + ".conf");
        }
        saveIfAbsent(dataFolder, EditorLayouts.JOB_FILE);
        saveIfAbsent(dataFolder, EditorLayouts.LIST_FILE);
        saveShippedJobs(dataFolder);
        saveShippedContracts(dataFolder);
        saveSharedTheme(dataFolder);
        reportCorrectedLines(
                LanguageFileUpdates.bringUpToDate(getClass().getClassLoader(), MESSAGES, dataFolder.resolve(MESSAGES)));
    }

    private void saveSharedTheme(Path dataFolder) {
        Path shared = ThemeFiles.shared(dataFolder, THEME_FOLDER);
        if (Files.isRegularFile(shared)) {
            return;
        }
        try (InputStream shipped = plugin.getResource("theme.conf")) {
            if (shipped == null) {
                return;
            }
            Path folder = shared.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Files.copy(shipped, shared);
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger()
                    .warn("Cannot write the theme to {}. The shipped palette is used.", shared, unwritable);
        }
    }

    private void saveShippedJobs(Path dataFolder) {
        try {
            JobsCatalogue.writeShippedFiles(
                    dataFolder.resolve("jobs"), getClass().getClassLoader());
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger().error("Cannot write the shipped job files", unwritable);
        }
    }

    private void saveShippedContracts(Path dataFolder) {
        try {
            ContractsCatalogue.writeShippedFiles(
                    dataFolder.resolve("contracts"), getClass().getClassLoader());
        } catch (IOException unwritable) {
            plugin.getSLF4JLogger().error("Cannot write the shipped contract files", unwritable);
        }
    }

    private void saveIfAbsent(Path dataFolder, String resource) {
        if (Files.isRegularFile(dataFolder.resolve(resource))) {
            return;
        }
        plugin.saveResource(resource, false);
    }

    private void reportCorrectedLines(LanguageFileUpdates.Report report) {
        if (!report.updated().isEmpty()) {
            plugin.getSLF4JLogger()
                    .info(
                            "Corrected {} language lines nobody had changed: {}",
                            report.updated().size(),
                            report.updated());
        }
    }
}
