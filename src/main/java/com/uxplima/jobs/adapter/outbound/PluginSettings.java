package com.uxplima.jobs.adapter.outbound;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.uxplima.jobs.adapter.outbound.config.BoosterFiles;
import com.uxplima.jobs.adapter.outbound.economy.EconomyOptions;
import com.uxplima.jobs.domain.BoosterCombination;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.DecayRule;
import com.uxplima.jobs.domain.IncomeCap;
import com.uxplima.jobs.domain.NumericNodes;
import com.uxplima.jobs.domain.PlacedLedger;
import com.uxplima.jobs.domain.ProgressAlerts;
import com.uxplima.jobs.domain.Protections;
import com.uxplima.jobs.domain.Rules;
import com.uxplima.jobs.domain.SlotRule;
import com.uxplima.uxmlib.board.BoardCalendar;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardSettings;
import com.uxplima.uxmlib.claim.ClaimSettings;
import com.uxplima.uxmlib.config.FeatureFiles;
import com.uxplima.uxmlib.config.HoconConfig;
import com.uxplima.uxmlib.storage.sql.StorageSettings;
import com.uxplima.uxmlib.storage.sync.DataSynchronizers;
import com.uxplima.uxmlib.text.language.LanguageSettings;
import org.jspecify.annotations.Nullable;

public final class PluginSettings {

    public static final List<String> FEATURE_FILES = List.of("display", "economy", "protections");

    public static List<String> bringFeatureFilesUpToDate(Path folder, ClassLoader resources) {
        return FeatureFiles.bringUpToDate(folder, FEATURE_FILES, resources, OPERATOR_LISTS);
    }

    private static final long MINUTE = 60_000L;
    private static final long DAY = 24 * 60 * MINUTE;

    private static final List<String> SHIPPED_CURRENCIES = List.of("vault", "exp");

    private static final String[] OPERATOR_LISTS = {"economy.placeholder", "economy.bridges", "progress-alerts.at"};

    public static boolean bringUpToDate(Path file, ClassLoader resources) {
        Objects.requireNonNull(file, "file");
        Objects.requireNonNull(resources, "resources");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        return HoconConfig.load(file).mergeDefaults("config.conf", resources, OPERATOR_LISTS);
    }

    public record Snapshot(
            LanguageSettings language,
            Storage storage,
            Rules rules,
            Retention retention,
            Permissions permissions,
            Display display,
            Dialogs dialogs,
            Report report,
            Economy economy,
            Zones zones,
            Signs signs,
            Claims claims,
            ServerAccount serverAccount,
            Set<String> artificialSpawnReasons,
            Set<String> bossMobs,
            PlaceholderSource placeholderActions,
            boolean editorEnabled,
            Board leaderboard) {

        public Snapshot {
            Objects.requireNonNull(language, "language");
            Objects.requireNonNull(storage, "storage");
            Objects.requireNonNull(leaderboard, "leaderboard");
            Objects.requireNonNull(rules, "rules");
            Objects.requireNonNull(retention, "retention");
            Objects.requireNonNull(permissions, "permissions");
            Objects.requireNonNull(display, "display");
            Objects.requireNonNull(dialogs, "dialogs");
            Objects.requireNonNull(report, "report");
            Objects.requireNonNull(economy, "economy");
            Objects.requireNonNull(zones, "zones");
            Objects.requireNonNull(signs, "signs");
            Objects.requireNonNull(claims, "claims");
            Objects.requireNonNull(serverAccount, "serverAccount");
            Objects.requireNonNull(placeholderActions, "placeholderActions");
            artificialSpawnReasons = Set.copyOf(artificialSpawnReasons);
            bossMobs = Set.copyOf(bossMobs);
        }

        public Locale defaultLocale() {
            return language.defaultLocale();
        }
    }

    public record Board(
            int chatLines,
            String emptyHead,
            Set<BoardPeriod> periods,
            java.time.ZoneId zone,
            java.time.DayOfWeek weekStart,
            int keepWindows) {

        public Board {
            Objects.requireNonNull(emptyHead, "emptyHead");
            Objects.requireNonNull(zone, "zone");
            Objects.requireNonNull(weekStart, "weekStart");
            periods = Set.copyOf(Objects.requireNonNull(periods, "periods"));
            if (emptyHead.isBlank()) {
                throw new IllegalArgumentException("leaderboard.empty-head must name a head, got nothing");
            }
            if (chatLines < 1) {
                throw new IllegalArgumentException("leaderboard.chat-lines must be at least 1, got: " + chatLines);
            }
            if (keepWindows < 1) {
                throw new IllegalArgumentException("leaderboard.keep-windows must be at least 1, got: " + keepWindows);
            }
        }

        public BoardSettings shared(int size, java.time.Duration refresh) {
            return new BoardSettings(
                    size, refresh, periods, new BoardCalendar(zone, weekStart), keepWindows, emptyHead);
        }
    }

    public record Storage(
            StorageSettings settings,
            int leaderboardSize,
            long leaderboardRefreshMillis,
            long flushMillis,
            Duration syncEvery) {

        public Storage {
            Objects.requireNonNull(settings, "settings");
            Objects.requireNonNull(syncEvery, "syncEvery");
        }
    }

    public record Permissions(long refreshMillis) {

        public Permissions {
            if (refreshMillis < 1000) {
                throw new IllegalArgumentException("a permission refresh is at least a second, got: " + refreshMillis);
            }
        }
    }

    public record Retention(
            long ledgerMillis,
            long prunePeriodMillis,
            long decayMillis,
            long payoutMillis,
            long exploredMillis,
            int exploredRowsPerPlayer) {}

    public record Display(
            boolean actionBar,
            boolean actionBarDefaultOn,
            long actionBarLingerMillis,
            boolean bossBar,
            boolean bossBarDefaultOn,
            long bossBarLingerMillis,
            boolean chatPrefix,
            String levelUpSound,
            boolean firework,
            String fireworkColour,
            String fireworkShape,
            int broadcastFromLevel,
            List<String> levelUpActions,
            List<String> paidActions,
            long emptyAccountNoticeMillis) {

        public Display(
                boolean actionBar,
                boolean actionBarDefaultOn,
                long actionBarLingerMillis,
                boolean bossBar,
                boolean bossBarDefaultOn,
                long bossBarLingerMillis,
                boolean chatPrefix,
                String levelUpSound,
                boolean firework,
                String fireworkColour,
                String fireworkShape,
                int broadcastFromLevel,
                List<String> levelUpActions,
                List<String> paidActions) {
            this(
                    actionBar,
                    actionBarDefaultOn,
                    actionBarLingerMillis,
                    bossBar,
                    bossBarDefaultOn,
                    bossBarLingerMillis,
                    chatPrefix,
                    levelUpSound,
                    firework,
                    fireworkColour,
                    fireworkShape,
                    broadcastFromLevel,
                    levelUpActions,
                    paidActions,
                    60_000L);
        }

        public Display {
            levelUpActions = List.copyOf(Objects.requireNonNull(levelUpActions, "levelUpActions"));
            paidActions = List.copyOf(Objects.requireNonNull(paidActions, "paidActions"));
        }

        public Display(
                boolean actionBar,
                boolean actionBarDefaultOn,
                long actionBarLingerMillis,
                boolean bossBar,
                boolean bossBarDefaultOn,
                long bossBarLingerMillis,
                boolean chatPrefix,
                String levelUpSound,
                boolean firework,
                String fireworkColour,
                String fireworkShape,
                int broadcastFromLevel) {
            this(
                    actionBar,
                    actionBarDefaultOn,
                    actionBarLingerMillis,
                    bossBar,
                    bossBarDefaultOn,
                    bossBarLingerMillis,
                    chatPrefix,
                    levelUpSound,
                    firework,
                    fireworkColour,
                    fireworkShape,
                    broadcastFromLevel,
                    List.of(),
                    List.of());
        }
    }

    public record Dialogs(boolean enabled, boolean confirmBeforeLeaving) {}

    public record Report(boolean enabled, long windowMillis, double alertMultiple, int alertMinimumSample) {}

    public record Economy(EconomyOptions options, long batchMillis) {

        public Economy {
            Objects.requireNonNull(options, "options");
        }

        public List<String> currencies() {
            return options.currencies();
        }
    }

    public record Zones(
            boolean enabled, String wandMaterial, long regenerationIntervalMillis, int regenerationBatch, Frame frame) {

        public Zones {
            Objects.requireNonNull(wandMaterial, "wandMaterial");
            Objects.requireNonNull(frame, "frame");
        }
    }

    public record Frame(
            boolean enabled, long periodMillis, double step, int maximumPoints, String colour, float particleSize) {

        public Frame {
            Objects.requireNonNull(colour, "colour");
            if (!(step > 0)) {
                throw new IllegalArgumentException("a frame step is above zero, got: " + step);
            }
            if (maximumPoints < 8) {
                throw new IllegalArgumentException("a frame holds at least its eight corners, got: " + maximumPoints);
            }
        }
    }

    public record PlaceholderSource(long minimumMillis, double maximumStep) {

        public PlaceholderSource {
            if (minimumMillis <= 0) {
                throw new IllegalArgumentException("a placeholder rate limit is above zero, got: " + minimumMillis);
            }
            if (!(maximumStep > 0)) {
                throw new IllegalArgumentException("a placeholder step ceiling is above zero, got: " + maximumStep);
            }
        }
    }

    public record Signs(boolean enabled, String marker, long refreshMillis) {

        public Signs {
            Objects.requireNonNull(marker, "marker");
            if (marker.isBlank()) {
                throw new IllegalArgumentException("a sign marker is a word an operator types, and it is not blank");
            }
        }
    }

    public record Claims(boolean enabled, ClaimSettings source) {

        public Claims {
            Objects.requireNonNull(source, "source");
        }
    }

    public record ServerAccount(boolean enabled, String holder, boolean payWhatIsLeft) {}

    private final Path file;

    private volatile Snapshot current;

    public PluginSettings(Path file) {
        this.file = Objects.requireNonNull(file, "file");
        this.current = read();
    }

    private BoosterCombination combineRule() {
        Path boosters = file.resolveSibling("boosters.conf");
        if (!Files.isRegularFile(boosters)) {
            return BoosterCombination.HIGHEST;
        }
        return BoosterCombination.byId(BoosterFiles.combineRule(boosters)).orElse(BoosterCombination.HIGHEST);
    }

    public Snapshot current() {
        return current;
    }

    private final List<Runnable> afterReload = new ArrayList<>();

    public void afterReload(Runnable action) {
        afterReload.add(Objects.requireNonNull(action, "action"));
    }

    public void reload() {
        this.current = read();
        for (Runnable action : afterReload) {
            action.run();
        }
    }

    private Snapshot read() {
        HoconConfig config = HoconConfig.load(file);
        FeatureFiles.readInto(
                config, Objects.requireNonNull(file.toAbsolutePath().getParent(), "folder"), FEATURE_FILES);
        return new Snapshot(
                language(config),
                storage(config),
                rules(config, combineRule()),
                retention(config),
                new Permissions(Math.max(1000, (long) (config.getDouble("permissions.refresh-seconds", 20) * 1000))),
                display(config),
                new Dialogs(
                        config.getBoolean("display.dialogs.enabled", true),
                        config.getBoolean("employment.confirm-before-leaving", true)),
                report(config),
                economy(config),
                zones(config),
                new Signs(
                        config.getBoolean("signs.enabled", true),
                        config.getString("signs.marker", "[uxmjobs]"),
                        Math.max(1000, (long) (config.getDouble("signs.refresh-seconds", 60) * 1000))),
                new Claims(config.getBoolean("claims.enabled", true), claimSettings(config)),
                serverAccount(config),
                words(config, "protections.artificial-spawn-reasons"),
                words(config, "protections.boss-mobs"),
                new PlaceholderSource(
                        Math.max(1000, (long) (config.getDouble("placeholder-actions.minimum-seconds", 5) * 1000)),
                        Math.max(0.000001, config.getDouble("placeholder-actions.maximum-step", 100))),
                config.getBoolean("editor.enabled", true),
                board(config));
    }

    private static Board board(HoconConfig config) {
        return new Board(
                config.getInt("leaderboard.chat-lines", 10),
                config.getString("leaderboard.empty-head", "entity/player/wide/steve"),
                periods(config.getList("leaderboard.periods", String.class)),
                zone(config.getString("leaderboard.time-zone", "")),
                weekStart(config.getString("leaderboard.week-starts", "monday")),
                config.getInt("leaderboard.keep-windows", 12));
    }

    private static Set<BoardPeriod> periods(List<String> written) {
        if (written.isEmpty()) {
            return java.util.EnumSet.allOf(BoardPeriod.class);
        }
        Set<BoardPeriod> periods = java.util.EnumSet.noneOf(BoardPeriod.class);
        for (String word : written) {
            periods.add(BoardPeriod.byWord(word.toLowerCase(Locale.ROOT).strip())
                    .orElseThrow(() -> new IllegalArgumentException("leaderboard.periods names no period: " + word
                            + ". It takes alltime, monthly, weekly and daily")));
        }
        return periods;
    }

    private static java.time.ZoneId zone(String written) {
        if (written.isBlank()) {
            return java.time.ZoneId.systemDefault();
        }
        try {
            return java.time.ZoneId.of(written.strip());
        } catch (java.time.DateTimeException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.time-zone is not a time zone: " + written + ". Write one such as Europe/Istanbul",
                    unknown);
        }
    }

    private static java.time.DayOfWeek weekStart(String written) {
        try {
            return java.time.DayOfWeek.valueOf(written.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            throw new IllegalArgumentException(
                    "leaderboard.week-starts is not a day: " + written + ". Write one such as monday", unknown);
        }
    }

    private static Rules rules(HoconConfig config, BoosterCombination boosters) {
        return new Rules(
                new SlotRule(new NumericNodes(
                        prefix(config.getString("slots.node", "uxmjobs.slots.")),
                        config.getDouble("slots.default", 3),
                        NumericNodes.Pick.HIGHEST)),
                new PlacedLedger(config.getBoolean("ledger.enabled", true), (long)
                        (config.getDouble("ledger.retention-days", 14) * DAY)),
                new DecayRule(
                        config.getBoolean("decay.enabled", true),
                        config.getInt("decay.threshold", 64),
                        config.getDouble("decay.step", 0.01),
                        config.getDouble("decay.floor", 0.25),
                        (long) (config.getDouble("decay.recovery-minutes", 10) * MINUTE),
                        config.getInt("decay.region-chunks", 4)),
                protections(config),
                caps(config),
                boosters,
                config.getBoolean("tax.enabled", false),
                config.getDouble("tax.rate", 0.05),
                prefix(config.getString("tax.node", "uxmjobs.tax.")),
                config.getString("tax.bypass", "uxmjobs.tax.bypass"),
                config.getDouble("claims.foreign-claim-multiplier", 0.0),
                config.getDouble("claims.own-claim-multiplier", 1.0),
                (long) (config.getDouble("employment.rejoin-cooldown-seconds", 3600) * 1000),
                config.getDouble("employment.keep-on-return", 0.5),
                (long) (config.getDouble("income-cap.window-minutes", 60) * MINUTE),
                progressAlerts(config));
    }

    private static ProgressAlerts progressAlerts(HoconConfig config) {
        List<ProgressAlerts.Milestone> milestones = new ArrayList<>();
        for (String at : config.keys("progress-alerts.at")) {
            List<String> actions = config.getList("progress-alerts.at." + at + ".actions", String.class);
            if (actions.isEmpty()) {
                continue;
            }
            milestones.add(new ProgressAlerts.Milestone(fractionOf(at), actions));
        }
        return new ProgressAlerts(milestones);
    }

    private static double fractionOf(String key) {
        try {
            return Double.parseDouble(key.trim()) / 100d;
        } catch (NumberFormatException notANumber) {
            throw new IllegalArgumentException(
                    "a progress alert is written under its percentage, as 25 or 50, got: " + key, notANumber);
        }
    }

    private static Protections protections(HoconConfig config) {
        return new Protections(
                config.getDouble("protections.spawner-fraction", 0.1),
                config.getDouble("protections.artificial-fraction", 0.1),
                config.getDouble("protections.hopper-fed-fraction", 0.2),
                config.getDouble("protections.hand-fed-bonus", 1.25),
                words(config, "protections.generator-materials"),
                config.getBoolean("protections.pay-in-creative", false),
                config.getBoolean("protections.pay-for-fertilised", false),
                words(config, "protections.forbidden-vehicles"),
                words(config, "protections.disabled-worlds"),
                config.getDouble("protections.damage-share", 0.5));
    }

    private static Map<Currency, IncomeCap> caps(HoconConfig config) {
        Map<Currency, IncomeCap> caps = new EnumMap<>(Currency.class);
        for (Currency currency : Currency.values()) {
            double cap = config.getDouble("income-cap." + currency.id() + ".cap", 0);
            double softness = config.getDouble("income-cap." + currency.id() + ".softness", 1.0);
            caps.put(currency, cap > 0 ? new IncomeCap(cap, softness) : IncomeCap.NONE);
        }
        return caps;
    }

    private static Storage storage(HoconConfig config) {
        return new Storage(
                StorageSettings.read(config, "storage", "jobs.db", "uxmjobs_"),
                config.getInt("storage.leaderboard-size", 100),
                (long) (config.getDouble("storage.leaderboard-refresh-seconds", 120) * 1000),
                (long) (Math.max(1, config.getDouble("storage.flush-seconds", 30)) * 1000),
                DataSynchronizers.every(config, "storage"));
    }

    private static Retention retention(HoconConfig config) {
        return new Retention(
                (long) (config.getDouble("ledger.retention-days", 14) * DAY),
                (long) (config.getDouble("ledger.prune-interval-minutes", 60) * MINUTE),
                (long) (config.getDouble("decay.retention-days", 7) * DAY),
                (long) (config.getDouble("report.retention-days", 7) * DAY),
                (long) (config.getDouble("explore.retention-days", 30) * DAY),
                config.getInt("explore.rows-per-player", 5000));
    }

    private static Display display(HoconConfig config) {
        return new Display(
                config.getBoolean("display.action-bar.enabled", true),
                config.getBoolean("display.action-bar.default-on", true),
                (long) (config.getDouble("display.action-bar.linger-seconds", 3) * 1000),
                config.getBoolean("display.boss-bar.enabled", true),
                config.getBoolean("display.boss-bar.default-on", false),
                (long) (config.getDouble("display.boss-bar.linger-seconds", 5) * 1000),
                config.getBoolean("display.chat-prefix.enabled", false),
                config.getString("display.level-up.sound", "entity.player.levelup"),
                config.getBoolean("display.level-up.firework", true),
                config.getString("display.level-up.firework-colour", "#4ecca3"),
                config.getString("display.level-up.firework-shape", "ball"),
                config.getInt("display.level-up.broadcast-from-level", 25),
                config.getList("display.level-up.actions", String.class),
                config.getList("display.paid.actions", String.class),
                (long) (config.getDouble("display.paid.empty-account-notice-seconds", 60) * 1000));
    }

    private static ClaimSettings claimSettings(HoconConfig config) {
        return new ClaimSettings() {

            @Override
            public List<String> keys(String path) {
                return config.keys(path);
            }

            @Override
            public boolean getBoolean(String path, boolean fallback) {
                return config.getBoolean(path, fallback);
            }

            @Override
            public String getString(String path, String fallback) {
                return config.getString(path, fallback);
            }
        };
    }

    private static Report report(HoconConfig config) {
        return new Report(
                config.getBoolean("report.enabled", true),
                (long) (config.getDouble("report.window-minutes", 60) * MINUTE),
                config.getDouble("report.alert-multiple", 10.0),
                config.getInt("report.alert-minimum-sample", 5));
    }

    private static Economy economy(HoconConfig config) {
        return new Economy(
                new EconomyOptions(
                        currencies(config),
                        Math.max(1, config.getLong("economy.treasury-wait-ms", 250)),
                        placeholderCurrencies(config),
                        bridges(config)),
                (long) (config.getDouble("economy.batch-seconds", 5) * 1000));
    }

    private static List<String> currencies(HoconConfig config) {
        if (config.nodeAt("economy", "currency").virtual()) {
            return SHIPPED_CURRENCIES;
        }
        List<String> written = config.getList("economy.currency", String.class);
        List<String> named = new ArrayList<>();
        for (String name : written.isEmpty() ? List.of(config.getString("economy.currency", "")) : written) {
            String trimmed = name.trim();
            if (!trimmed.isEmpty()) {
                named.add(trimmed);
            }
        }
        return List.copyOf(named);
    }

    private static List<EconomyOptions.PlaceholderCurrency> placeholderCurrencies(HoconConfig config) {
        List<EconomyOptions.PlaceholderCurrency> found = new ArrayList<>();
        for (String id : config.keys("economy.placeholder")) {
            String path = "economy.placeholder." + id + ".";
            found.add(new EconomyOptions.PlaceholderCurrency(
                    id,
                    config.getString(path + "balance", ""),
                    config.getString(path + "take", ""),
                    config.getString(path + "thousands", "")));
        }
        return List.copyOf(found);
    }

    private static List<EconomyOptions.Bridge> bridges(HoconConfig config) {
        List<EconomyOptions.Bridge> found = new ArrayList<>();
        for (String id : config.keys("economy.bridges")) {
            String path = "economy.bridges." + id + ".";
            found.add(new EconomyOptions.Bridge(
                    id,
                    config.getString(path + "plugin", ""),
                    config.getString(path + "class", ""),
                    config.getString(path + "access", "service"),
                    config.getString(path + "accessor", ""),
                    config.getString(path + "balance-method", ""),
                    config.getString(path + "take-method", ""),
                    config.getString(path + "argument", "offline-player"),
                    config.getString(path + "answer", "boolean"),
                    config.getString(path + "currencies", "one"),
                    config.getString(path + "currency-class", ""),
                    config.getString(path + "currency-lookup", ""),
                    config.getBoolean(path + "take-negates", false),
                    config.getString(path + "caller", "")));
        }
        return List.copyOf(found);
    }

    private static Zones zones(HoconConfig config) {
        return new Zones(
                config.getBoolean("zones.enabled", true),
                config.getString("zones.wand-material", "golden_hoe"),
                (long) (config.getDouble("zones.regeneration-interval-seconds", 30) * 1000),
                config.getInt("zones.regeneration-batch", 200),
                new Frame(
                        config.getBoolean("zones.frame.enabled", true),
                        (long) (config.getDouble("zones.frame.refresh-seconds", 1) * 1000),
                        Math.max(0.05, config.getDouble("zones.frame.step", 1)),
                        Math.max(8, config.getInt("zones.frame.maximum-points", 800)),
                        config.getString("zones.frame.colour", "#4ecca3"),
                        (float) config.getDouble("zones.frame.size", 1)));
    }

    private static ServerAccount serverAccount(HoconConfig config) {
        return new ServerAccount(
                config.getBoolean("server-account.enabled", false),
                config.getString("server-account.holder", ""),
                config.getBoolean("server-account.pay-what-is-left", true));
    }

    private static Set<String> words(HoconConfig config, String path) {
        Set<String> found = new LinkedHashSet<>();
        for (String word : config.getList(path, String.class)) {
            found.add(word.trim().toLowerCase(Locale.ROOT));
        }
        return Set.copyOf(found);
    }

    private static String prefix(String written) {
        String trimmed = written.trim();
        return trimmed.endsWith(".") ? trimmed : trimmed + ".";
    }

    private static LanguageSettings language(HoconConfig config) {
        return new LanguageSettings(
                localeOf(config.getString("language.default", "en"), Locale.ENGLISH),
                config.getBoolean("language.follow-client", true),
                forcedLocale(config.getString("language.force", "")));
    }

    private static @Nullable Locale forcedLocale(String tag) {
        return tag.isBlank() ? null : localeOf(tag, Locale.ENGLISH);
    }

    private static Locale localeOf(String tag, Locale fallback) {
        Locale locale = Locale.forLanguageTag(tag.trim().replace('_', '-'));
        return locale.getLanguage().isEmpty() ? fallback : locale;
    }
}
