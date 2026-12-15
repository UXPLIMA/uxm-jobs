package com.uxplima.jobs.adapter.outbound.config;

import java.util.List;

final class Keys {

    private Keys() {}

    static final List<String> JOB = List.of(
            "name",
            "description",
            "icon",
            "curve",
            "level-cap",
            "seats",
            "join-cost",
            "leave-cost",
            "currency",
            "bounds",
            "requirements",
            "actions",
            "rewards");

    static final List<String> CURVE = List.of("shape", "base", "step", "factor", "maximum-level");

    static final List<String> NUMERIC_NODE = List.of("default", "node");

    static final List<String> LEAVE_COST = List.of("default", "nodes");

    static final List<String> BOUND = List.of("floor", "ceiling");

    static final List<String> PRICE =
            List.of("money", "experience", "points", "from-level", "until-level", "soft-limit");

    static final List<String> REWARD = List.of("icon", "requirements", "actions", "automatic");

    static final List<String> BOOSTER = List.of("node", "multiplier", "jobs", "currencies");

    static final List<String> CONTRACT = List.of(
            "name",
            "description",
            "icon",
            "job",
            "cost",
            "currency",
            "duration-hours",
            "slots",
            "requirements",
            "cancel-cooldown-minutes",
            "working-hours",
            "in-shift",
            "out-of-shift",
            "promotion");

    static final List<String> SHOP_ENTRY = List.of(
            "name",
            "description",
            "icon",
            "order",
            "cost",
            "job",
            "job-level",
            "total-level",
            "permission",
            "stock",
            "actions");

    static final List<String> PROMOTION = List.of("goal", "deadline-hours", "success", "failure");

    static final List<String> SCHEDULED_BOOSTER = List.of("multiplier", "jobs", "currencies", "days", "start", "end");
}
