package com.uxplima.jobs.adapter.inbound.command;

import java.util.Objects;

import com.uxplima.jobs.application.message.Keys;
import com.uxplima.jobs.domain.AbuseGrade;
import com.uxplima.jobs.domain.PlacedLedger;

public final class JobsWords {

    public enum Step {
        BASE,
        DECAY,
        BOOSTER,
        ZONE,
        CLAIM,
        BOUNDED,
        CAP,
        TAX
    }

    private JobsWords() {}

    public static Keys of(PlacedLedger.Verdict verdict) {
        return switch (Objects.requireNonNull(verdict, "verdict")) {
            case PAY -> Keys.WORD_VERDICT_PAY;
            case PLACED_BY_PLAYER -> Keys.WORD_VERDICT_PLACED_BY_PLAYER;
            case ALREADY_PAID_HERE -> Keys.WORD_VERDICT_ALREADY_PAID_HERE;
        };
    }

    public static Keys of(AbuseGrade.Reason reason) {
        return switch (Objects.requireNonNull(reason, "reason")) {
            case NONE -> Keys.WORD_REASON_NONE;
            case CREATIVE -> Keys.WORD_REASON_CREATIVE;
            case DISABLED_WORLD -> Keys.WORD_REASON_DISABLED_WORLD;
            case FORBIDDEN_VEHICLE -> Keys.WORD_REASON_FORBIDDEN_VEHICLE;
            case FERTILISED -> Keys.WORD_REASON_FERTILISED;
            case GENERATOR_BLOCK -> Keys.WORD_REASON_GENERATOR_BLOCK;
            case DAMAGE_SHARE -> Keys.WORD_REASON_DAMAGE_SHARE;
            case SPAWNER -> Keys.WORD_REASON_SPAWNER;
            case ARTIFICIAL_SPAWN -> Keys.WORD_REASON_ARTIFICIAL_SPAWN;
            case HOPPER_FED -> Keys.WORD_REASON_HOPPER_FED;
            case HAND_FED -> Keys.WORD_REASON_HAND_FED;
        };
    }

    public static Keys of(Step step) {
        return switch (Objects.requireNonNull(step, "step")) {
            case BASE -> Keys.WORD_STEP_BASE;
            case DECAY -> Keys.WORD_STEP_DECAY;
            case BOOSTER -> Keys.WORD_STEP_BOOSTER;
            case ZONE -> Keys.WORD_STEP_ZONE;
            case CLAIM -> Keys.WORD_STEP_CLAIM;
            case BOUNDED -> Keys.WORD_STEP_BOUNDED;
            case CAP -> Keys.WORD_STEP_CAP;
            case TAX -> Keys.WORD_STEP_TAX;
        };
    }
}
