package com.uxplima.jobs.adapter.inbound.listener;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import com.uxplima.jobs.adapter.outbound.PaymentFeedback;
import com.uxplima.jobs.adapter.outbound.SharedJobFeed;
import com.uxplima.jobs.application.PayForWork;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.domain.ActionType;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Payslip;
import com.uxplima.jobs.domain.WorkCircumstance;
import com.uxplima.jobs.domain.WorkEvent;
import com.uxplima.uxmlib.scheduler.Scheduler;
import org.slf4j.Logger;

public final class WorkReporter {

    private final PayForWork payForWork;
    private final EmploymentRepository repository;
    private final PaymentFeedback feedback;
    private final Scheduler scheduler;
    private final Logger logger;
    private final LastPayments lastPayments;
    private final SharedJobFeed feed;

    public WorkReporter(
            PayForWork payForWork,
            EmploymentRepository repository,
            PaymentFeedback feedback,
            Scheduler scheduler,
            Logger logger,
            LastPayments lastPayments,
            SharedJobFeed feed) {
        this.payForWork = Objects.requireNonNull(payForWork, "payForWork");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.lastPayments = Objects.requireNonNull(lastPayments, "lastPayments");
        this.feed = Objects.requireNonNull(feed, "feed");
    }

    public void report(Player player, ActionType type, String target, Location where) {
        Objects.requireNonNull(where, "where");
        report(player, WorkEvent.at(player.getUniqueId(), type, clean(target), blockAt(where), circumstance(player)));
    }

    public void report(Player player, ActionType type, String target) {
        report(player, WorkEvent.of(player.getUniqueId(), type, clean(target), circumstance(player)));
    }

    public void report(Player player, WorkEvent work) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(work, "work");
        if (work.target().isBlank()) {
            return;
        }
        scheduler.async(() -> {
            try {
                Payslip slip = payForWork.pay(work);
                if (slip.payments().isEmpty()) {
                    return;
                }
                lastPayments.remember(player.getUniqueId(), slip);
                feed.announce(player.getUniqueId(), slip);
                feedback.show(player, slip, repository.of(player.getUniqueId()));
            } catch (RuntimeException paymentFailed) {
                logger.error("A payment for {} failed", work.type().id(), paymentFailed);
            }
        });
    }

    public static WorkCircumstance circumstance(Player player) {
        Entity vehicle = player.getVehicle();
        return new WorkCircumstance(
                player.getWorld().getName(),
                player.getGameMode() == GameMode.CREATIVE,
                false,
                false,
                false,
                false,
                false,
                false,
                1.0,
                vehicle == null ? "" : vehicle.getType().name().toLowerCase(Locale.ROOT),
                false);
    }

    public static BlockRef blockAt(Location where) {
        return new BlockRef(where.getWorld().getName(), where.getBlockX(), where.getBlockY(), where.getBlockZ());
    }

    private static String clean(String target) {
        return target.trim().toLowerCase(Locale.ROOT).replace("minecraft:", "");
    }
}
