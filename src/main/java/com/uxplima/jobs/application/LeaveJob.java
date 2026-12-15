package com.uxplima.jobs.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.PlayerNodes;
import com.uxplima.jobs.application.port.Wallet;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.Variables;

public final class LeaveJob {

    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final PlayerNodes nodes;
    private final Wallet wallet;
    private final Clock clock;

    public LeaveJob(
            JobCatalogue catalogue, EmploymentRepository repository, PlayerNodes nodes, Wallet wallet, Clock clock) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public sealed interface Outcome {

        record Left(Job job, double cost, double archivedExperience) implements Outcome {}

        record UnknownJob(String wanted) implements Outcome {}

        record NotHeld(Job job) implements Outcome {}

        record CannotAfford(Job job, double cost) implements Outcome {}
    }

    public Optional<Double> costFor(UUID player, JobId job) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(job, "job");
        Optional<Job> found = catalogue.byId(job);
        PlayerJobs held = repository.of(player);
        if (found.isEmpty() || !held.holds(job)) {
            return Optional.empty();
        }
        return Optional.of(costOf(player, found.get(), held));
    }

    public Outcome leave(UUID player, String wanted) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(wanted, "wanted");
        Optional<Job> found = jobNamed(wanted);
        if (found.isEmpty()) {
            return new Outcome.UnknownJob(wanted);
        }
        Job job = found.get();
        PlayerJobs held = repository.of(player);
        if (!held.holds(job.id())) {
            return new Outcome.NotHeld(job);
        }
        double cost = costOf(player, job, held);
        if (cost > 0 && !wallet.charge(player, job.currency(), cost)) {
            return new Outcome.CannotAfford(job, cost);
        }
        double experience = held.in(job.id()).map(Employment::experience).orElse(0.0);
        repository.save(player, held.without(job.id(), clock.millis()));
        return new Outcome.Left(job, cost, experience);
    }

    private double costOf(UUID player, Job job, PlayerJobs held) {
        double experience = held.in(job.id()).map(Employment::experience).orElse(0.0);
        int level = job.curve().levelFor(experience);
        Variables variables = Variables.of(Map.of(
                "level", (double) level,
                "experience", experience,
                "jobs_held", (double) held.held()));
        List<String> heldNodes = nodes.heldOf(player, job.leaveCost().byNode().keySet());
        return job.leaveCost().resolve(heldNodes, variables);
    }

    private Optional<Job> jobNamed(String wanted) {
        try {
            return catalogue.byId(JobId.of(wanted));
        } catch (IllegalArgumentException notAJobName) {
            return Optional.empty();
        }
    }
}
