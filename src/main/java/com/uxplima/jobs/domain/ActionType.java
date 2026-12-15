package com.uxplima.jobs.domain;

import java.util.Locale;
import java.util.Optional;

public enum ActionType {
    MINE("mine", TargetKind.BLOCK, true, false),

    BLOCK_DROP("block_drop", TargetKind.ITEM, true, false),

    PLACE("place", TargetKind.BLOCK, false, true),

    STRIP("strip", TargetKind.BLOCK, true, false),

    WAX("wax", TargetKind.BLOCK, true, false),

    SCRAPE("scrape", TargetKind.BLOCK, true, false),

    BRUSH("brush", TargetKind.BLOCK, true, false),

    KILL("kill", TargetKind.ENTITY, false, false),

    MOB_DROP("mob_drop", TargetKind.ITEM, false, false),

    KILL_JOB("kill_job", TargetKind.JOB, false, false),

    BREED("breed", TargetKind.ENTITY, false, false),

    TAME("tame", TargetKind.ENTITY, false, false),

    MILK("milk", TargetKind.ENTITY, false, false),

    SHEAR("shear", TargetKind.ITEM, false, false),

    DYE("dye", TargetKind.ITEM, false, false),

    FISH_ITEM("fish_item", TargetKind.ITEM, false, false),

    FISH_MOB("fish_mob", TargetKind.ENTITY, false, false),

    BUCKET_FILL("bucket_fill", TargetKind.ITEM, false, false),

    RECEIVE("receive", TargetKind.ITEM, false, false),

    CRAFT("craft", TargetKind.ITEM, false, false),

    SMELT("smelt", TargetKind.ITEM, false, false),

    CAMPFIRE("campfire", TargetKind.ITEM, false, false),

    BREW("brew", TargetKind.ITEM, false, false),

    ENCHANT("enchant", TargetKind.ENCHANTMENT, false, false),

    REPAIR("repair", TargetKind.ITEM, false, false),

    SMITH("smith", TargetKind.ITEM, false, false),

    GRIND("grind", TargetKind.ITEM, false, false),

    TRADE("trade", TargetKind.ITEM, false, false),

    EXPLORE("explore", TargetKind.CHUNK, false, false),

    PLACEHOLDER("placeholder", TargetKind.PLACEHOLDER, false, false);

    public enum TargetKind {
        BLOCK,
        ITEM,
        ENTITY,
        ENCHANTMENT,
        JOB,
        CHUNK,
        PLACEHOLDER
    }

    private final String id;
    private final TargetKind targetKind;
    private final boolean readsWorldBlock;
    private final boolean marksWorldBlock;

    ActionType(String id, TargetKind targetKind, boolean readsWorldBlock, boolean marksWorldBlock) {
        this.id = id;
        this.targetKind = targetKind;
        this.readsWorldBlock = readsWorldBlock;
        this.marksWorldBlock = marksWorldBlock;
    }

    public String id() {
        return id;
    }

    public TargetKind targetKind() {
        return targetKind;
    }

    public boolean readsWorldBlock() {
        return readsWorldBlock;
    }

    public boolean marksWorldBlock() {
        return marksWorldBlock;
    }

    public static Optional<ActionType> byId(String raw) {
        String wanted = raw.trim().toLowerCase(Locale.ROOT);
        for (ActionType type : values()) {
            if (type.id.equals(wanted)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
