package com.uxplima.jobs.adapter.inbound.listener;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.jobs.adapter.outbound.PluginSettings;
import com.uxplima.jobs.adapter.outbound.content.ContentTargets;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.WorkCircumstance;
import com.uxplima.jobs.domain.WorkEvent;

public final class CombatListener implements Listener {

    private static final String SPAWN_REASON = "spawn_reason";

    private final WorkReporter reporter;
    private final EmploymentRepository repository;
    private final org.bukkit.NamespacedKey spawnKey;
    private final java.util.function.Supplier<PluginSettings.Snapshot> settings;

    private final ContentTargets targets;

    private final org.bukkit.Server server;

    private final Map<UUID, Map<UUID, Double>> damage = new ConcurrentHashMap<>();

    public CombatListener(
            WorkReporter reporter,
            EmploymentRepository repository,
            org.bukkit.plugin.Plugin plugin,
            java.util.function.Supplier<PluginSettings.Snapshot> settings,
            ContentTargets targets) {
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.spawnKey = new org.bukkit.NamespacedKey(Objects.requireNonNull(plugin, "plugin"), SPAWN_REASON);
        this.settings = Objects.requireNonNull(settings, "settings");
        this.targets = Objects.requireNonNull(targets, "targets");
        this.server = Objects.requireNonNull(plugin, "plugin").getServer();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        event.getEntity()
                .getPersistentDataContainer()
                .set(
                        spawnKey,
                        PersistentDataType.STRING,
                        event.getSpawnReason().name().toLowerCase(Locale.ROOT));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof LivingEntity victim)) {
            return;
        }
        attackerOf(event.getDamager())
                .ifPresent(attacker -> damage.computeIfAbsent(victim.getUniqueId(), key -> new ConcurrentHashMap<>())
                        .merge(attacker.getUniqueId(), event.getFinalDamage(), Double::sum));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity victim = event.getEntity();
        Map<UUID, Double> shares = damage.remove(victim.getUniqueId());
        Player killer = victim.getKiller();
        if (killer == null) {
            killer = whoDidMostOfIt(shares);
        }
        if (killer == null) {
            return;
        }
        WorkCircumstance circumstance = circumstanceOf(killer, victim, shares);
        String type = targets.nameOf(victim);
        int howMany = targets.countOf(victim);
        reporter.report(
                killer, new WorkEvent(killer.getUniqueId(), ActionType.KILL, type, null, 1, howMany, circumstance));
        for (ItemStack drop : event.getDrops()) {
            reporter.report(
                    killer,
                    new WorkEvent(
                            killer.getUniqueId(),
                            ActionType.MOB_DROP,
                            targets.nameOf(drop),
                            null,
                            1,
                            drop.getAmount(),
                            circumstance));
        }
        if (victim instanceof Player killed) {
            payTheBounty(killer, killed, circumstance);
        }
    }

    private void payTheBounty(Player killer, Player killed, WorkCircumstance circumstance) {
        for (Employment employment :
                repository.of(killed.getUniqueId()).employments().values()) {
            reporter.report(
                    killer,
                    new WorkEvent(
                            killer.getUniqueId(),
                            ActionType.KILL_JOB,
                            employment.job().value(),
                            null,
                            1,
                            circumstance));
        }
    }

    private WorkCircumstance circumstanceOf(Player killer, LivingEntity victim, Map<UUID, Double> shares) {
        PluginSettings.Snapshot snapshot = settings.get();
        String reason = victim.getPersistentDataContainer().getOrDefault(spawnKey, PersistentDataType.STRING, "");
        WorkCircumstance base = WorkReporter.circumstance(killer);
        return new WorkCircumstance(
                base.world(),
                base.creative(),
                reason.equals("spawner"),
                snapshot.artificialSpawnReasons().contains(reason) && !reason.equals("spawner"),
                false,
                false,
                false,
                snapshot.bossMobs().contains(targets.nameOf(victim)),
                shareOf(killer, shares),
                base.vehicle(),
                false);
    }

    private static double shareOf(Player killer, @org.jspecify.annotations.Nullable Map<UUID, Double> shares) {
        if (shares == null || shares.isEmpty()) {
            return 1.0;
        }
        Map<UUID, Double> copy = new HashMap<>(shares);
        double total = copy.values().stream().mapToDouble(Double::doubleValue).sum();
        if (!(total > 0)) {
            return 1.0;
        }
        return copy.getOrDefault(killer.getUniqueId(), 0.0) / total;
    }

    private java.util.Optional<Player> attackerOf(Entity damager) {
        if (damager instanceof Player player) {
            return java.util.Optional.of(player);
        }
        if (damager instanceof org.bukkit.entity.Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return java.util.Optional.of(shooter);
        }
        return ownerOf(damager);
    }

    private @org.jspecify.annotations.Nullable Player whoDidMostOfIt(
            @org.jspecify.annotations.Nullable Map<UUID, Double> shares) {
        if (shares == null || shares.isEmpty()) {
            return null;
        }
        return shares.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .map(server::getPlayer)
                .orElse(null);
    }

    private java.util.Optional<Player> ownerOf(Entity damager) {
        java.util.Optional<java.util.UUID> owner = targets.petOwner(damager);
        if (owner.isEmpty() && damager instanceof org.bukkit.entity.Tameable tamed && tamed.isTamed()) {
            org.bukkit.entity.AnimalTamer tamer = tamed.getOwner();
            owner = tamer == null ? java.util.Optional.empty() : java.util.Optional.of(tamer.getUniqueId());
        }
        return owner.map(server::getPlayer).filter(java.util.Objects::nonNull);
    }
}
