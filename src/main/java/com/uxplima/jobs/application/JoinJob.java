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
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.application.port.Wallet;
import com.uxplima.jobs.domain.Archive;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.JobId;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.Rules;
import com.uxplima.jobs.domain.Variables;

public final class JoinJob {

    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final PlayerNodes nodes;
    private final Wallet wallet;
    private final RewardActions rewards;
    private final Clock clock;
    private final java.util.function.Supplier<Rules> rules;

    public JoinJob(
            JobCatalogue catalogue,
            EmploymentRepository repository,
            PlayerNodes nodes,
            Wallet wallet,
            RewardActions rewards,
            Clock clock,
            java.util.function.Supplier<Rules> rules) {
        this.catalogue = Objects.requireNonNull(catalogue, "catalogue");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.nodes = Objects.requireNonNull(nodes, "nodes");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    public sealed interface Outcome {

        record Joined(Job job, Employment employment, double restored) implements Outcome {}

        record UnknownJob(String wanted) implements Outcome {}

        record AlreadyHeld(Job job) implements Outcome {}

        record NoSlot(int limit) implements Outcome {}

        record NoSeats(Job job, int seats) implements Outcome {}

        record CoolingDown(Job job, long millisLeft) implements Outcome {}

        record NotQualified(Job job) implements Outcome {}

        record CannotAffordFee(Job job, double fee) implements Outcome {}
    }

    public Outcome join(UUID player, String wanted) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(wanted, "wanted");
        Optional<Job> found = jobNamed(wanted);
        if (found.isEmpty()) {
            return new Outcome.UnknownJob(wanted);
        }
        Job job = found.get();
        PlayerJobs held = repository.of(player);
        Optional<Outcome> refused = whatStandsInTheWay(player, job, held);
        if (refused.isPresent()) {
            return refused.get();
        }
        Rules current = rules.get();
        long now = clock.millis();
        Optional<Archive> archive = held.archived(job.id());
        if (!rewards.allows(player, job.requirements(), Map.of("job", job.id().value()))) {
            return new Outcome.NotQualified(job);
        }
        double fee = job.joinCost().evaluate(Variables.NONE);
        if (fee > 0 && !wallet.charge(player, job.currency(), fee)) {
            return new Outcome.CannotAffordFee(job, fee);
        }

        double restored = archive.map(row -> row.experienceOnReturn(current.keepOnReturn()))
                .orElse(0.0);
        Employment employment = new Employment(job.id(), restored, now);
        repository.save(player, held.with(employment));
        return new Outcome.Joined(job, employment, restored);
    }

    public boolean couldJoin(UUID player, Job job) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(job, "job");
        return whatStandsInTheWay(player, job, repository.of(player)).isEmpty();
    }

    private Optional<Outcome> whatStandsInTheWay(UUID player, Job job, PlayerJobs held) {
        if (held.holds(job.id())) {
            return Optional.of(new Outcome.AlreadyHeld(job));
        }
        Rules current = rules.get();
        List<Double> slotNodes =
                nodes.numbersUnder(player, current.slots().nodes().prefix());
        if (!current.slots().hasRoom(held.held(), slotNodes)) {
            return Optional.of(new Outcome.NoSlot(current.slots().limitFor(slotNodes)));
        }
        if (job.hasSeatLimit() && seatsTaken(job.id()) >= job.seats()) {
            return Optional.of(new Outcome.NoSeats(job, job.seats()));
        }
        Optional<Archive> archive = held.archived(job.id());
        long cooldown = current.rejoinCooldownMillis();
        long now = clock.millis();
        if (archive.isPresent() && !archive.get().mayRejoinAt(now, cooldown)) {
            return Optional.of(
                    new Outcome.CoolingDown(job, cooldown - (now - archive.get().leftAtMillis())));
        }
        return Optional.empty();
    }

    private int seatsTaken(JobId job) {
        return repository.seatsTaken().getOrDefault(job, 0);
    }

    private Optional<Job> jobNamed(String wanted) {
        try {
            return catalogue.byId(JobId.of(wanted));
        } catch (IllegalArgumentException notAJobName) {
            return Optional.empty();
        }
    }
}
