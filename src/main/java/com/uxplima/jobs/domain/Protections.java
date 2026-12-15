package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record Protections(
        double spawnerFraction,
        double artificialFraction,
        double hopperFedFraction,
        double handFedBonus,
        Set<String> generatorMaterials,
        boolean payInCreative,
        boolean payForFertilised,
        Set<String> forbiddenVehicles,
        Set<String> disabledWorlds,
        double damageShare) {

    public Protections {
        generatorMaterials = lowerCase(Objects.requireNonNull(generatorMaterials, "generatorMaterials"));
        forbiddenVehicles = lowerCase(Objects.requireNonNull(forbiddenVehicles, "forbiddenVehicles"));
        disabledWorlds = lowerCase(Objects.requireNonNull(disabledWorlds, "disabledWorlds"));
        requireFraction(spawnerFraction, "spawner-fraction");
        requireFraction(artificialFraction, "artificial-fraction");
        requireFraction(hopperFedFraction, "hopper-fed-fraction");
        if (!Double.isFinite(handFedBonus) || handFedBonus < 0) {
            throw new IllegalArgumentException("hand-fed-bonus is zero or more, got: " + handFedBonus);
        }
        if (!(damageShare >= 0) || damageShare > 1) {
            throw new IllegalArgumentException("damage-share sits between zero and one, got: " + damageShare);
        }
    }

    public AbuseGrade gradeOf(ActionType type, WorkCircumstance work) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(work, "work");
        Optional<AbuseGrade> nothing = paysNothing(type, work);
        return nothing.orElseGet(() -> paysLess(work));
    }

    private Optional<AbuseGrade> paysNothing(ActionType type, WorkCircumstance work) {
        if (disabledWorlds.contains(work.world().toLowerCase(Locale.ROOT))) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.DISABLED_WORLD));
        }
        if (!payInCreative && work.creative()) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.CREATIVE));
        }
        if (!work.vehicle().isEmpty()
                && forbiddenVehicles.contains(work.vehicle().toLowerCase(Locale.ROOT))) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.FORBIDDEN_VEHICLE));
        }
        if (!payForFertilised && work.fertilised()) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.FERTILISED));
        }
        if (work.generatorBlock() && type.readsWorldBlock()) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.GENERATOR_BLOCK));
        }
        if (isKill(type) && !work.bossMob() && work.damageShare() < damageShare) {
            return Optional.of(new AbuseGrade(0, AbuseGrade.Reason.DAMAGE_SHARE));
        }
        return Optional.empty();
    }

    private AbuseGrade paysLess(WorkCircumstance work) {
        if (work.spawnerSpawned()) {
            return new AbuseGrade(spawnerFraction, AbuseGrade.Reason.SPAWNER);
        }
        if (work.artificiallySpawned()) {
            return new AbuseGrade(artificialFraction, AbuseGrade.Reason.ARTIFICIAL_SPAWN);
        }
        if (work.hopperFed()) {
            return new AbuseGrade(hopperFedFraction, AbuseGrade.Reason.HOPPER_FED);
        }
        if (work.handFed()) {
            return new AbuseGrade(handFedBonus, AbuseGrade.Reason.HAND_FED);
        }
        return AbuseGrade.FULL;
    }

    public boolean isGeneratorMaterial(String material) {
        return generatorMaterials.contains(material.toLowerCase(Locale.ROOT));
    }

    public boolean paysIn(String world) {
        return !disabledWorlds.contains(world.toLowerCase(Locale.ROOT));
    }

    private static boolean isKill(ActionType type) {
        return type == ActionType.KILL || type == ActionType.MOB_DROP;
    }

    private static Set<String> lowerCase(Set<String> values) {
        return values.stream().map(value -> value.toLowerCase(Locale.ROOT)).collect(Collectors.toUnmodifiableSet());
    }

    private static void requireFraction(double value, String name) {
        if (!(value >= 0) || value > 1) {
            throw new IllegalArgumentException(name + " sits between zero and one, got: " + value);
        }
    }
}
