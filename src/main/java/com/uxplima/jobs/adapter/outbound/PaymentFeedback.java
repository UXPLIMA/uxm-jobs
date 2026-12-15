package com.uxplima.jobs.adapter.outbound;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.FireworkEffect;
import org.bukkit.Server;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;

import net.kyori.adventure.bossbar.BossBar;

import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.LevelReward;
import com.uxplima.jobs.domain.Payslip;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;
import org.slf4j.Logger;

public final class PaymentFeedback {

    private final Server server;
    private final Scheduler scheduler;
    private final Messages messages;
    private final ActionBarManager actionBars;
    private final BossBarManager bossBars;
    private final JobCatalogue catalogue;
    private final ContractCatalogue contracts;
    private final RewardActions rewards;
    private final LevelPermissions permissions;
    private final Logger logger;
    private final java.util.function.Supplier<PluginSettings.Display> display;

    private final Set<UUID> actionBarOff = ConcurrentHashMap.newKeySet();

    private final Set<UUID> bossBarOn = ConcurrentHashMap.newKeySet();

    private final Map<UUID, Long> toldAt = new ConcurrentHashMap<>();

    public PaymentFeedback(
            Server server,
            Scheduler scheduler,
            Messages messages,
            ActionBarManager actionBars,
            BossBarManager bossBars,
            JobCatalogue catalogue,
            ContractCatalogue contracts,
            RewardActions rewards,
            LevelPermissions permissions,
            Logger logger,
            java.util.function.Supplier<PluginSettings.Display> display) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.actionBars = Objects.requireNonNull(actionBars, "actionBars");
        this.bossBars = Objects.requireNonNull(bossBars, "bossBars");
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.display = Objects.requireNonNull(display, "display");
    }

    public void show(Player player, Payslip slip, PlayerJobs held) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(slip, "slip");
        if (!slip.paidAnything() && !slip.wentUnpaid()) {
            return;
        }
        scheduler.entity(player, () -> {
            tellThemTheAccountIsEmpty(player, slip);
            drawActionBar(player, slip);
            drawBossBar(player, slip, held);
            slip.milestones().forEach(milestone -> announce(player, milestone));
            runEffects(
                    player,
                    display.get().paidActions(),
                    Map.of(
                            "money", format(slip.total(Currency.MONEY)),
                            "experience", format(slip.total(Currency.EXPERIENCE)),
                            "points", format(slip.total(Currency.POINTS))));
            slip.levelUps().forEach(levelUp -> celebrate(player, levelUp, held));
            slip.promotions().forEach(promotion -> runThePromotion(player, promotion));
        });
    }

    public boolean wantsActionBar(UUID player) {
        PluginSettings.Display settings = display.get();
        if (!settings.actionBar()) {
            return false;
        }
        return settings.actionBarDefaultOn() != actionBarOff.contains(player);
    }

    public boolean toggleActionBar(UUID player) {
        if (actionBarOff.remove(player)) {
            return display.get().actionBarDefaultOn();
        }
        actionBarOff.add(player);
        return !display.get().actionBarDefaultOn();
    }

    public boolean wantsBossBar(UUID player) {
        PluginSettings.Display settings = display.get();
        if (!settings.bossBar()) {
            return false;
        }
        return settings.bossBarDefaultOn() != bossBarOn.contains(player);
    }

    public boolean toggleBossBar(UUID player) {
        if (bossBarOn.remove(player)) {
            return display.get().bossBarDefaultOn();
        }
        bossBarOn.add(player);
        return !display.get().bossBarDefaultOn();
    }

    public void forget(UUID player) {
        toldAt.remove(player);
        actionBarOff.remove(player);
        bossBarOn.remove(player);
        bossBars.hide(player);
        actionBars.clear(player);
    }

    private void tellThemTheAccountIsEmpty(Player player, Payslip slip) {
        if (!slip.wentUnpaid()) {
            return;
        }
        long now = System.currentTimeMillis();
        Long last = toldAt.get(player.getUniqueId());
        if (last != null && now - last < display.get().emptyAccountNoticeMillis()) {
            return;
        }
        toldAt.put(player.getUniqueId(), now);
        messages.send(player, Keys.SERVER_ACCOUNT_EMPTY);
    }

    private void runThePromotion(Player player, Payslip.PromotionAnswered promotion) {
        contracts
                .byId(promotion.contractId())
                .ifPresent(contract -> rewards.run(
                        player.getUniqueId(),
                        promotion.reached()
                                ? contract.promotion().success()
                                : contract.promotion().failure(),
                        Map.of("player", player.getName(), "contract", contract.id())));
    }

    private void drawActionBar(Player player, Payslip slip) {
        if (!wantsActionBar(player.getUniqueId())) {
            return;
        }
        String job = slip.payments().getFirst().job().value();
        actionBars.show(
                player,
                messages.render(
                        player,
                        Keys.PAY_ACTION_BAR,
                        Text.placeholder("money_amount", format(slip.total(Currency.MONEY))),
                        Text.placeholder("experience", format(slip.total(Currency.EXPERIENCE))),
                        Text.placeholder("job", nameOf(player, job))),
                Duration.ofMillis(display.get().actionBarLingerMillis()));
    }

    private void drawBossBar(Player player, Payslip slip, PlayerJobs held) {
        if (!wantsBossBar(player.getUniqueId())) {
            return;
        }
        Job job = catalogue.byId(slip.payments().getFirst().job()).orElse(null);
        Employment employment = job == null ? null : held.in(job.id()).orElse(null);
        if (job == null || employment == null) {
            return;
        }
        float progress = (float) job.curve().progressAt(employment.experience());
        BossBar bar = bossBars.dynamic(
                player,
                messages.render(
                        player,
                        Keys.BOSS_BAR_PROGRESS,
                        Text.placeholder("job", job.nameIn(languageOf(player))),
                        Text.placeholder("level_number", String.valueOf(employment.levelOn(job.curve()))),
                        Text.placeholder("progress", format(progress * 100))),
                viewer -> progress);
        bossBars.show(
                player,
                bar,
                com.uxplima.uxmlib.hud.BossBarMode.DYNAMIC,
                Duration.ofMillis(display.get().bossBarLingerMillis()));
    }

    private void announce(Player player, Payslip.MilestoneCrossed milestone) {
        Job job = catalogue.byId(milestone.job()).orElse(null);
        if (job == null) {
            return;
        }
        rewards.run(
                player.getUniqueId(),
                milestone.actions(),
                Map.of(
                        "player",
                        player.getName(),
                        "job",
                        job.id().value(),
                        "job_name",
                        job.nameIn(languageOf(player)),
                        "percent",
                        String.valueOf(Math.round(milestone.fraction() * 100))));
    }

    private void celebrate(Player player, Payslip.LevelUp levelUp, PlayerJobs held) {
        Job job = catalogue.byId(levelUp.job()).orElse(null);
        if (job == null) {
            return;
        }
        messages.send(
                player,
                Keys.JOB_LEVEL_UP,
                Text.placeholder("job", job.nameIn(languageOf(player))),
                Text.placeholder("level_number", String.valueOf(levelUp.to())));
        for (int level : levelUp.levelsReached()) {
            job.rewardAt(level)
                    .filter(LevelReward::automatic)
                    .ifPresent(reward -> rewards.run(
                            player.getUniqueId(),
                            reward.actions(),
                            Map.of(
                                    "player",
                                    player.getName(),
                                    "job",
                                    job.id().value(),
                                    "level",
                                    String.valueOf(level))));
        }
        permissions.refresh(player, held);
        playTheCelebration(player, job, levelUp);
    }

    private void playTheCelebration(Player player, Job job, Payslip.LevelUp levelUp) {
        PluginSettings.Display settings = display.get();
        sound(player, settings.levelUpSound());
        runEffects(
                player,
                settings.levelUpActions(),
                Map.of(
                        "job", job.id().value(),
                        "job_name", job.nameIn(languageOf(player)),
                        "level", String.valueOf(levelUp.to())));
        if (settings.firework()) {
            launchFirework(player, settings);
        }
        if (settings.broadcastFromLevel() > 0 && levelUp.to() >= settings.broadcastFromLevel()) {
            messages.send(
                    server,
                    Keys.JOB_LEVEL_UP_BROADCAST,
                    Text.placeholder("player", player.getName()),
                    Text.placeholder("job", job.nameIn(languageOf(player))),
                    Text.placeholder("level_number", String.valueOf(levelUp.to())));
        }
    }

    private void runEffects(Player player, java.util.List<String> actions, Map<String, String> tokens) {
        if (actions.isEmpty()) {
            return;
        }
        Map<String, String> filled = new java.util.HashMap<>(tokens);
        filled.put("player", player.getName());
        rewards.run(player.getUniqueId(), actions, Map.copyOf(filled));
    }

    private void sound(Player player, String name) {
        if (name.isBlank()) {
            return;
        }
        try {
            player.playSound(net.kyori.adventure.sound.Sound.sound(
                    net.kyori.adventure.key.Key.key(keyed(name)),
                    net.kyori.adventure.sound.Sound.Source.MASTER,
                    1.0f,
                    1.0f));
        } catch (RuntimeException unknown) {
            logger.warn("No sound is called {}", name);
        }
    }

    private static String keyed(String name) {
        String trimmed = name.trim().toLowerCase(java.util.Locale.ROOT);
        return trimmed.indexOf(':') >= 0 ? trimmed : "minecraft:" + trimmed;
    }

    private void launchFirework(Player player, PluginSettings.Display settings) {
        Firework firework = player.getWorld().spawn(player.getLocation(), Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
                .withColor(colourOf(settings.fireworkColour()))
                .with(shapeOf(settings.fireworkShape()))
                .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);
    }

    private org.bukkit.Color colourOf(String hex) {
        try {
            return org.bukkit.Color.fromRGB(Integer.parseInt(hex.trim().replace("#", ""), 16) & 0xFFFFFF);
        } catch (RuntimeException notAColour) {
            logger.warn("{} is not a colour a firework can be", hex);
            return org.bukkit.Color.fromRGB(0x4ECCA3);
        }
    }

    private FireworkEffect.Type shapeOf(String name) {
        for (FireworkEffect.Type type : FireworkEffect.Type.values()) {
            if (type.name().equalsIgnoreCase(name.trim())) {
                return type;
            }
        }
        logger.warn("{} is not a firework shape", name);
        return FireworkEffect.Type.BALL;
    }

    private String nameOf(Player player, String jobId) {
        return catalogue
                .byId(com.uxplima.jobs.domain.JobId.of(jobId))
                .map(job -> job.nameIn(languageOf(player)))
                .orElse(jobId);
    }

    private String languageOf(Player player) {
        return messages.localeOf(player).toLanguageTag().toLowerCase(java.util.Locale.ROOT);
    }

    public static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
