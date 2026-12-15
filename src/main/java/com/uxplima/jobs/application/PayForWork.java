package com.uxplima.jobs.application;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import com.uxplima.jobs.application.port.BlockLedger;
import com.uxplima.jobs.application.port.BoosterSource;
import com.uxplima.jobs.application.port.Clock;
import com.uxplima.jobs.application.port.ContractCatalogue;
import com.uxplima.jobs.application.port.ContractRepository;
import com.uxplima.jobs.application.port.DecayCounters;
import com.uxplima.jobs.application.port.EmploymentRepository;
import com.uxplima.jobs.application.port.IncomeWindows;
import com.uxplima.jobs.application.port.JobCatalogue;
import com.uxplima.jobs.application.port.LandClaims;
import com.uxplima.jobs.application.port.PayoutLog;
import com.uxplima.jobs.application.port.PlayerNodes;
import com.uxplima.jobs.application.port.Wallet;
import com.uxplima.jobs.application.port.ZoneMultipliers;
import com.uxplima.jobs.domain.BlockRef;
import com.uxplima.jobs.domain.Booster;
import com.uxplima.jobs.domain.Currency;
import com.uxplima.jobs.domain.DecayCounter;
import com.uxplima.jobs.domain.Employment;
import com.uxplima.jobs.domain.Job;
import com.uxplima.jobs.domain.LedgerEntry;
import com.uxplima.jobs.domain.Modifiers;
import com.uxplima.jobs.domain.Payment;
import com.uxplima.jobs.domain.Payslip;
import com.uxplima.jobs.domain.PlacedLedger;
import com.uxplima.jobs.domain.PlayerJobs;
import com.uxplima.jobs.domain.PricedAction;
import com.uxplima.jobs.domain.ProgressAlerts;
import com.uxplima.jobs.domain.RegionKey;
import com.uxplima.jobs.domain.Rules;
import com.uxplima.jobs.domain.SignedContract;
import com.uxplima.jobs.domain.Variables;
import com.uxplima.jobs.domain.Wages;
import com.uxplima.jobs.domain.WorkEvent;

public final class PayForWork {

    private final JobCatalogue catalogue;
    private final EmploymentRepository repository;
    private final BlockLedger ledger;
    private final DecayCounters counters;
    private final IncomeWindows windows;
    private final BoosterSource boosters;
    private final ZoneMultipliers zones;
    private final LandClaims claims;
    private final PlayerNodes nodes;
    private final Wallet wallet;
    private final PayoutLog log;
    private final ContractCatalogue contracts;
    private final ContractRepository signatures;
    private final Clock clock;
    private final Supplier<Rules> rules;
    private final ExperienceBoards boards;

    public PayForWork(Ports ports, Supplier<Rules> rules, ExperienceBoards boards) {
        Objects.requireNonNull(ports, "ports");
        this.catalogue = ports.catalogue();
        this.repository = ports.repository();
        this.ledger = ports.ledger();
        this.counters = ports.counters();
        this.windows = ports.windows();
        this.boosters = ports.boosters();
        this.zones = ports.zones();
        this.claims = ports.claims();
        this.nodes = ports.nodes();
        this.wallet = ports.wallet();
        this.log = ports.log();
        this.contracts = ports.contracts();
        this.signatures = ports.signatures();
        this.clock = ports.clock();
        this.rules = Objects.requireNonNull(rules, "rules");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public record Ports(
            JobCatalogue catalogue,
            EmploymentRepository repository,
            BlockLedger ledger,
            DecayCounters counters,
            IncomeWindows windows,
            BoosterSource boosters,
            ZoneMultipliers zones,
            LandClaims claims,
            PlayerNodes nodes,
            Wallet wallet,
            PayoutLog log,
            ContractCatalogue contracts,
            ContractRepository signatures,
            Clock clock) {}

    public Payslip pay(WorkEvent work) {
        Objects.requireNonNull(work, "work");
        Rules current = rules.get();
        PlayerJobs held = repository.of(work.player());
        if (held.employments().isEmpty()) {
            return Payslip.NONE;
        }
        List<Job> paying = jobsPricing(held, work);
        if (paying.isEmpty()) {
            return Payslip.NONE;
        }

        long now = clock.millis();
        PlacedLedger.Verdict verdict = ledgerVerdict(current, work, now);
        Map<String, SignedContract> signed = signatures.of(work.player());
        Circumstances circumstances = circumstancesOf(current, work, verdict, signed, now);

        List<Payment> payments = new ArrayList<>();
        List<Payslip.LevelUp> levelUps = new ArrayList<>();
        List<Payslip.MilestoneCrossed> milestones = new ArrayList<>();
        PlayerJobs after = held;
        for (Job job : paying) {
            PricedAction action = job.prices().find(work.type(), work.target()).orElseThrow();
            after = payOne(work, job, action, circumstances, after, payments, levelUps, milestones);
        }
        double unpaid = settle(work, current, after, payments, now);
        markTheLedger(current, work, verdict, payments, now);
        List<Payslip.PromotionAnswered> promotions = advanceContracts(work, payments, signed, now);
        return new Payslip(payments, levelUps, unpaid, promotions, milestones);
    }

    private Circumstances circumstancesOf(
            Rules current, WorkEvent work, PlacedLedger.Verdict verdict, Map<String, SignedContract> signed, long now) {
        Modifiers shared = new Modifiers(
                decayFactor(current, work, now),
                current.protections().gradeOf(work.type(), work.circumstance()),
                1,
                1,
                claimMultiplier(current, work),
                1);
        return new Circumstances(current, verdict, shared, now, signed);
    }

    private record Circumstances(
            Rules rules,
            PlacedLedger.Verdict verdict,
            Modifiers modifiers,
            long nowMillis,
            Map<String, SignedContract> signed) {}

    private PlayerJobs payOne(
            WorkEvent work,
            Job job,
            PricedAction action,
            Circumstances shared,
            PlayerJobs held,
            List<Payment> payments,
            List<Payslip.LevelUp> levelUps,
            List<Payslip.MilestoneCrossed> milestones) {
        Employment employment = held.in(job.id()).orElseThrow();
        int level = cappedLevel(work.player(), job, employment);
        double tax = taxRate(work.player(), shared.rules());
        Map<Currency, Double> paid = new EnumMap<>(Currency.class);
        for (Currency currency : action.wages().keySet()) {
            Payment payment = assess(work, job, action, currency, level, shared, tax);
            payments.add(payment);
            if (payment.isPaid()) {
                paid.put(currency, payment.amount());
                windows.add(work.player(), currency, payment.bounded());
            }
        }
        return apply(work, job, employment, held, paid, levelUps, milestones, shared.rules());
    }

    private Payment assess(
            WorkEvent work,
            Job job,
            PricedAction action,
            Currency currency,
            int level,
            Circumstances shared,
            double tax) {
        Modifiers modifiers = new Modifiers(
                shared.modifiers().decay(),
                shared.modifiers().grade(),
                boosterFactor(work, job, currency, shared),
                zoneFactor(work, currency),
                shared.modifiers().claim(),
                contractFactor(job, level, shared));
        return Wages.assess(
                job,
                action,
                currency,
                level,
                shared.verdict(),
                modifiers,
                shared.rules().capOf(currency),
                windows.earned(work.player(), currency),
                tax,
                variables(work, level),
                work.count());
    }

    private PlayerJobs apply(
            WorkEvent work,
            Job job,
            Employment employment,
            PlayerJobs held,
            Map<Currency, Double> paid,
            List<Payslip.LevelUp> levelUps,
            List<Payslip.MilestoneCrossed> milestones,
            Rules current) {
        double experience = paid.getOrDefault(Currency.EXPERIENCE, 0.0);
        double points = paid.getOrDefault(Currency.POINTS, 0.0);
        if (experience == 0 && points == 0) {
            return held;
        }
        PlayerJobs next = held;
        if (experience != 0) {
            int before = employment.levelOn(job.curve());
            Employment moved = employment.plus(experience);
            int after = Math.min(moved.levelOn(job.curve()), cappedLevel(work.player(), job, moved));
            next = next.with(moved);
            if (after > before) {
                levelUps.add(new Payslip.LevelUp(job.id(), before, after));
            }
            boards.earned(work.player(), job.id(), experience, Math.max(0, after - before));
            for (ProgressAlerts.Milestone crossed : current.progressAlerts()
                    .crossed(
                            job.curve().progressAt(employment.experience()),
                            job.curve().progressAt(moved.experience()))) {
                milestones.add(new Payslip.MilestoneCrossed(job.id(), crossed.fraction(), crossed.actions()));
            }
        }
        return points == 0 ? next : next.withPoints(next.points() + points);
    }

    private double settle(WorkEvent work, Rules current, PlayerJobs after, List<Payment> payments, long now) {
        if (payments.stream().noneMatch(Payment::isPaid)) {
            return 0;
        }
        repository.save(work.player(), after);
        double money = payments.stream()
                .filter(payment -> payment.currency() == Currency.MONEY)
                .mapToDouble(Payment::amount)
                .sum();
        double unpaid = 0;
        if (money > 0) {
            unpaid = Math.max(0, money - wallet.pay(work.player(), money));
        } else if (money < 0) {
            wallet.charge(work.player(), "", -money);
        }
        for (Payment payment : payments) {
            if (payment.isPaid()) {
                log.record(work.player(), payment, now);
            }
        }
        counted(current, work, now);
        return unpaid;
    }

    private void markTheLedger(
            Rules current, WorkEvent work, PlacedLedger.Verdict verdict, List<Payment> payments, long now) {
        Optional<BlockRef> where = work.location();
        if (!work.type().marksWorldBlock()
                || where.isEmpty()
                || !current.ledger().enabled()) {
            return;
        }
        BlockRef block = where.get();
        boolean paidNow = verdict.pays() && payments.stream().anyMatch(Payment::isPaid);
        ledger.write(current.ledger().marked(ledger.at(block), block, now, paidNow));
    }

    private PlacedLedger.Verdict ledgerVerdict(Rules current, WorkEvent work, long now) {
        Optional<BlockRef> where = work.location();
        if (where.isEmpty()) {
            return PlacedLedger.Verdict.PAY;
        }
        Optional<LedgerEntry> row = ledger.at(where.get());
        return work.type().marksWorldBlock()
                ? current.ledger().onPlace(row, now)
                : current.ledger().onWorldBlock(row, now);
    }

    private double decayFactor(Rules current, WorkEvent work, long now) {
        if (!current.decay().enabled()) {
            return 1.0;
        }
        RegionKey region = regionOf(current, work);
        DecayCounter counter = counters.of(work.player(), work.target(), region)
                .recovered(now, current.decay().recoveryMillis());
        return current.decay().factorFor(counter.count());
    }

    private void counted(Rules current, WorkEvent work, long now) {
        if (!current.decay().enabled()) {
            return;
        }
        RegionKey region = regionOf(current, work);
        DecayCounter counter = counters.of(work.player(), work.target(), region);
        counters.save(
                work.player(),
                work.target(),
                region,
                counter.counted(now, current.decay().recoveryMillis()));
    }

    private RegionKey regionOf(Rules current, WorkEvent work) {
        return work.location()
                .map(block -> RegionKey.of(block, current.decay().regionChunks()))
                .orElseGet(() -> new RegionKey(work.circumstance().world(), 0, 0));
    }

    private double claimMultiplier(Rules current, WorkEvent work) {
        Optional<BlockRef> where = work.location();
        if (where.isEmpty()) {
            return 1.0;
        }
        LandClaims.Verdict verdict = claims.at(work.player(), where.get());
        return current.claimMultiplier(verdict != LandClaims.Verdict.UNCLAIMED, verdict == LandClaims.Verdict.OWN);
    }

    private double boosterFactor(WorkEvent work, Job job, Currency currency, Circumstances shared) {
        List<Booster> live = boosters.liveFor(work.player(), job.id(), currency, shared.nowMillis());
        if (live.isEmpty()) {
            return 1.0;
        }
        List<Double> multipliers = live.stream()
                .map(booster -> booster.multiplier().evaluate(Variables.NONE))
                .toList();
        return shared.rules().boosters().combine(multipliers);
    }

    private double contractFactor(Job job, int level, Circumstances shared) {
        Optional<SignedContract> signature = liveContractFor(job, shared);
        if (signature.isEmpty()) {
            return 1.0;
        }
        return contracts
                .byId(signature.get().contractId())
                .map(contract -> contract.multiplierAt(clock.now(), Variables.of(Map.of("level", (double) level))))
                .orElse(1.0);
    }

    private List<Payslip.PromotionAnswered> advanceContracts(
            WorkEvent work, List<Payment> payments, Map<String, SignedContract> signed, long now) {
        if (signed.isEmpty()) {
            return List.of();
        }
        Map<String, SignedContract> next = new java.util.LinkedHashMap<>(signed);
        List<Payslip.PromotionAnswered> answered = new ArrayList<>();
        boolean changed = false;
        for (SignedContract signature : signed.values()) {
            if (!signature.isLive(now)) {
                continue;
            }
            double earned = experienceIn(payments, signature.job());
            SignedContract moved = earned > 0 ? signature.plus(earned) : signature;
            Optional<Payslip.PromotionAnswered> outcome = promotionOf(moved, now);
            if (outcome.isPresent()) {
                moved = moved.promotionAnswered();
                answered.add(outcome.get());
            }
            if (moved != signature) {
                next.put(signature.contractId(), moved);
                changed = true;
            }
        }
        if (changed) {
            signatures.save(work.player(), next);
        }
        return List.copyOf(answered);
    }

    private static Optional<Payslip.PromotionAnswered> promotionOf(SignedContract signature, long now) {
        if (!signature.promotionOpen()) {
            return Optional.empty();
        }
        if (signature.promotionReached()) {
            return Optional.of(new Payslip.PromotionAnswered(signature.contractId(), true));
        }
        return signature.promotionMissed(now)
                ? Optional.of(new Payslip.PromotionAnswered(signature.contractId(), false))
                : Optional.empty();
    }

    private static double experienceIn(List<Payment> payments, com.uxplima.jobs.domain.JobId job) {
        return payments.stream()
                .filter(payment -> payment.currency() == Currency.EXPERIENCE
                        && payment.job().equals(job))
                .mapToDouble(Payment::amount)
                .sum();
    }

    private static Optional<SignedContract> liveContractFor(Job job, Circumstances shared) {
        return shared.signed().values().stream()
                .filter(signature -> signature.job().equals(job.id()))
                .filter(signature -> signature.isLive(shared.nowMillis()))
                .findFirst();
    }

    private double zoneFactor(WorkEvent work, Currency currency) {
        return work.location()
                .map(block -> zones.at(work.player(), block, currency))
                .orElse(1.0);
    }

    private double taxRate(UUID player, Rules current) {
        if (!current.taxEnabled() || nodes.has(player, current.taxBypassNode())) {
            return 0;
        }
        List<Double> held = nodes.numbersUnder(player, current.taxNode());
        double lowest = current.taxRate();
        for (Double candidate : held) {
            if (candidate != null && Double.isFinite(candidate) && candidate < lowest) {
                lowest = candidate;
            }
        }
        return Math.max(0, Math.min(1, lowest));
    }

    private int cappedLevel(UUID player, Job job, Employment employment) {
        int cap = job.levelCapFor(nodes.numbersUnder(player, job.levelCap().prefix()));
        return Math.min(employment.levelOn(job.curve()), cap);
    }

    private Variables variables(WorkEvent work, int level) {
        return Variables.of(Map.of(
                "level",
                (double) level,
                "world_disabled",
                0.0,
                "damage_share",
                work.circumstance().damageShare(),
                "amount",
                work.amount()));
    }

    private List<Job> jobsPricing(PlayerJobs held, WorkEvent work) {
        List<Job> found = new ArrayList<>();
        for (Employment employment : held.employments().values()) {
            catalogue
                    .byId(employment.job())
                    .filter(job -> job.prices().find(work.type(), work.target()).isPresent())
                    .ifPresent(found::add);
        }
        return found;
    }
}
