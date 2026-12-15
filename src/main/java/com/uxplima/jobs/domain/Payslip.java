package com.uxplima.jobs.domain;

import java.util.List;
import java.util.Objects;

public record Payslip(
        List<Payment> payments,
        List<LevelUp> levelUps,
        double unpaidMoney,
        List<PromotionAnswered> promotions,
        List<MilestoneCrossed> milestones) {

    public static final Payslip NONE = new Payslip(List.of(), List.of(), 0, List.of(), List.of());

    public Payslip(
            List<Payment> payments, List<LevelUp> levelUps, double unpaidMoney, List<PromotionAnswered> promotions) {
        this(payments, levelUps, unpaidMoney, promotions, List.of());
    }

    public Payslip(List<Payment> payments, List<LevelUp> levelUps, double unpaidMoney) {
        this(payments, levelUps, unpaidMoney, List.of(), List.of());
    }

    public Payslip {
        payments = List.copyOf(Objects.requireNonNull(payments, "payments"));
        levelUps = List.copyOf(Objects.requireNonNull(levelUps, "levelUps"));
        promotions = List.copyOf(Objects.requireNonNull(promotions, "promotions"));
        milestones = List.copyOf(Objects.requireNonNull(milestones, "milestones"));
        if (!Double.isFinite(unpaidMoney) || unpaidMoney < 0) {
            throw new IllegalArgumentException("unpaid money is zero or more, got: " + unpaidMoney);
        }
    }

    public boolean wentUnpaid() {
        return unpaidMoney > 0;
    }

    public boolean paidAnything() {
        return payments.stream().anyMatch(Payment::isPaid);
    }

    public double total(Currency currency) {
        Objects.requireNonNull(currency, "currency");
        return payments.stream()
                .filter(payment -> payment.currency() == currency)
                .mapToDouble(Payment::amount)
                .sum();
    }

    public record PromotionAnswered(String contractId, boolean reached) {

        public PromotionAnswered {
            Objects.requireNonNull(contractId, "contractId");
        }
    }

    public record MilestoneCrossed(JobId job, double fraction, List<String> actions) {

        public MilestoneCrossed {
            Objects.requireNonNull(job, "job");
            actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
        }
    }

    public record LevelUp(JobId job, int from, int to) {

        public LevelUp {
            Objects.requireNonNull(job, "job");
        }

        public List<Integer> levelsReached() {
            return java.util.stream.IntStream.rangeClosed(from + 1, to).boxed().toList();
        }
    }
}
