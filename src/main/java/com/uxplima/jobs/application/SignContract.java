package com.uxplima.jobs.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.RewardActions;
import com.uxplima.jobs.application.port.Wallet;
import com.uxplima.jobs.domain.Contract;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.jobs.domain.Variables;

public final class SignContract {

    private final ContractCatalogue contracts;
    private final ContractRepository repository;
    private final EmploymentRepository employments;
    private final Wallet wallet;
    private final RewardActions rewards;
    private final Clock clock;

    public SignContract(
            ContractCatalogue contracts,
            ContractRepository repository,
            EmploymentRepository employments,
            Wallet wallet,
            RewardActions rewards,
            Clock clock) {
        this.contracts = Objects.requireNonNull(contracts, "contracts");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.employments = Objects.requireNonNull(employments, "employments");
        this.wallet = Objects.requireNonNull(wallet, "wallet");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public sealed interface Outcome {

        record Signed(Contract contract, SignedContract signature, double cost) implements Outcome {}

        record UnknownContract(String wanted) implements Outcome {}

        record AlreadySigned(Contract contract) implements Outcome {}

        record NotInTheJob(Contract contract) implements Outcome {}

        record NoSlots(Contract contract, int slots) implements Outcome {}

        record NotQualified(Contract contract) implements Outcome {}

        record CannotAfford(Contract contract, double cost) implements Outcome {}
    }

    public sealed interface Cancellation {

        record Cancelled(String id) implements Cancellation {}

        record NotSigned(String wanted) implements Cancellation {}

        record CoolingDown(Contract contract, long millisLeft) implements Cancellation {}
    }

    public Outcome sign(UUID player, String wanted) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(wanted, "wanted");
        Optional<Contract> found = contracts.byId(wanted.toLowerCase(java.util.Locale.ROOT));
        if (found.isEmpty()) {
            return new Outcome.UnknownContract(wanted);
        }
        Contract contract = found.get();
        Map<String, SignedContract> held = repository.of(player);
        long now = clock.millis();
        Optional<Outcome> refused = refusalFor(player, contract, held, now);
        if (refused.isPresent()) {
            return refused.get();
        }
        double cost = contract.cost().evaluate(Variables.NONE);
        if (cost > 0 && !wallet.charge(player, contract.currency(), cost)) {
            return new Outcome.CannotAfford(contract, cost);
        }

        SignedContract signature = SignedContract.signedNow(contract, now);
        Map<String, SignedContract> next = new LinkedHashMap<>(held);
        next.put(contract.id(), signature);
        repository.save(player, next);
        return new Outcome.Signed(contract, signature, cost);
    }

    private Optional<Outcome> refusalFor(UUID player, Contract contract, Map<String, SignedContract> held, long now) {
        if (isLive(Optional.ofNullable(held.get(contract.id())), now)) {
            return Optional.of(new Outcome.AlreadySigned(contract));
        }
        if (!employments.of(player).holds(contract.job())) {
            return Optional.of(new Outcome.NotInTheJob(contract));
        }
        if (contract.hasSlotLimit() && slotsTaken(contract) >= contract.slots()) {
            return Optional.of(new Outcome.NoSlots(contract, contract.slots()));
        }
        if (!rewards.allows(player, contract.requirements(), Map.of("contract", contract.id()))) {
            return Optional.of(new Outcome.NotQualified(contract));
        }
        return Optional.empty();
    }

    public Cancellation cancel(UUID player, String wanted) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(wanted, "wanted");
        Map<String, SignedContract> held = repository.of(player);
        Optional<SignedContract> found = Optional.ofNullable(held.get(wanted.toLowerCase(java.util.Locale.ROOT)));
        long now = clock.millis();
        if (!isLive(found, now)) {
            return new Cancellation.NotSigned(wanted);
        }
        SignedContract signature = found.get();
        Optional<Contract> contract = contracts.byId(signature.contractId());
        long cooldown = contract.map(Contract::cancelCooldownMillis).orElse(0L);
        if (!signature.mayCancelAt(now, cooldown)) {
            return new Cancellation.CoolingDown(contract.orElseThrow(), cooldown - (now - signature.signedAtMillis()));
        }
        Map<String, SignedContract> next = new LinkedHashMap<>(held);
        next.remove(signature.contractId());
        repository.save(player, next);
        return new Cancellation.Cancelled(signature.contractId());
    }

    private static boolean isLive(Optional<SignedContract> signature, long now) {
        return signature.filter(row -> row.isLive(now)).isPresent();
    }

    private int slotsTaken(Contract contract) {
        return repository.slotsTaken().getOrDefault(contract.id(), 0);
    }
}
